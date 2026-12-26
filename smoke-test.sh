#!/usr/bin/env bash
# Testa a pilha inteira pelo Nginx. Uso: docker compose up -d && ./smoke-test.sh
set -euo pipefail
URL="${1:-http://localhost:8080}"

for _ in $(seq 1 60); do
  curl -sf "$URL/actuator/health" >/dev/null && break
  sleep 2
done
curl -sf "$URL/actuator/health" | grep -q UP
echo "ok: aplicação responde pelo Nginx"

enviar() { curl -sf -X POST "$URL$1" -H 'Content-Type: application/json' -d "$2"; }
id() { grep -o '"id":[0-9]*' | head -1 | cut -d: -f2; }

filme=$(enviar /api/filmes '{"titulo":"Filme do Smoke Test","genero":"Drama","ano":2026}' | id)
usuario=$(enviar /api/usuarios '{"nome":"Smoke Test","anoNascimento":1990,"pais":"Brasil"}' | id)
enviar "/api/filmes/$filme/avaliacoes" "{\"usuarioId\":$usuario,\"nota\":5}" >/dev/null
echo "ok: filme cadastrado e avaliado"

docker compose run --rm etl
sql() { docker compose exec -T db psql -U movieflix -d movieflix -Atc "$1"; }
test "$(sql "SELECT count(*) FROM dw.fato_avaliacao WHERE origem = 'app'")" -ge 1
echo "ok: a avaliação feita na aplicação chegou ao DW"
antes=$(sql "SELECT count(*) FROM dw.fato_avaliacao")
docker compose run --rm etl >/dev/null
test "$(sql "SELECT count(*) FROM dw.fato_avaliacao")" = "$antes"
echo "ok: rodar o ETL de novo não duplica dados ($antes avaliações)"
curl -sf "$URL/api/insights" | grep -q '"maisPopulares":\[{'
echo "ok: Data Mart responde pela API"
