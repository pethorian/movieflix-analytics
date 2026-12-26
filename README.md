# MovieFlix Analytics

[![ci-cd](https://github.com/pethorian/movieflix-analytics/actions/workflows/ci-cd.yml/badge.svg)](https://github.com/pethorian/movieflix-analytics/actions/workflows/ci-cd.yml)

Projeto final da turma 1751. É uma aplicação web para cadastrar e avaliar filmes, com um fluxo de dados que leva as avaliações do Data Lake ao Data Mart e responde perguntas de negócio.

![Insights do Data Mart na aplicação](docs/insights.png)

## Como rodar

Você só precisa do Docker.

```bash
git clone https://github.com/pethorian/movieflix-analytics.git
cd movieflix-analytics
docker compose up -d --build
```

Abra <http://localhost:8080> (ou <http://movieflix.localhost:8080>). O ETL roda sozinho na primeira subida. Depois de cadastrar e avaliar filmes, atualize o Data Mart com:

```bash
docker compose run --rm etl
```

Para ver as consultas analíticas no terminal:

```bash
docker compose exec db psql -U movieflix -d movieflix -f /sql/consultas.sql
```

Para parar, use `docker compose down`. Com `-v`, os dados também são apagados.

## Arquitetura

```mermaid
flowchart LR
    U[Navegador] -->|:8080| N[Nginx<br>proxy reverso]
    N --> A[Aplicação<br>Spring Boot]
    A --> P[(PostgreSQL<br>schema public)]

    subgraph Data Lake
        C[catalogo/*.csv]
        G[ingestao/app/*.csv]
        O[ingestao/omdb/omdb.csv]
    end

    P -->|extração| G
    API[API do OMDb<br>opcional] --> O
    C --> E[ETL em Java]
    G --> E
    O --> E
    E --> W[(Data Warehouse<br>schema dw)]
    W --> M[(Data Mart<br>visões no schema mart)]
    M --> A
```

| Pasta | Conteúdo |
|---|---|
| `app/` | API e tela em Java 21 e Spring Boot, com Dockerfile multi-stage |
| `etl/` | ETL em Java (records e JDBC), DDL do DW e visões do Data Mart |
| `datalake/catalogo/` | CSVs brutos: `movies.csv`, `users.csv` e `ratings.csv` |
| `sql/consultas.sql` | Consultas analíticas |
| `nginx/default.conf` | Proxy reverso |
| `compose.yaml` | Sobe banco, aplicação, Nginx e ETL |
| `.github/workflows/ci-cd.yml` | Pipeline |

### Aplicação

| Método e rota | O que faz |
|---|---|
| `GET /api/filmes` | Lista os filmes com nota média |
| `POST /api/filmes` | Cadastra: `{"titulo":"Central do Brasil","genero":"Drama","ano":1998}` |
| `GET` e `POST /api/usuarios` | Lista e cadastra: `{"nome":"Ana","anoNascimento":1990,"pais":"Brasil"}` |
| `POST /api/filmes/{id}/avaliacoes` | Avalia de 1 a 5: `{"usuarioId":1,"nota":5}`. Avaliar de novo troca a nota |
| `GET /api/insights` | Lê as visões do Data Mart |
| `GET /actuator/health` | Usado no healthcheck e no smoke test |

### Nginx e DNS

Só o Nginx publica porta no host; a aplicação e o banco ficam na rede interna do Docker. O Nginx encontra a aplicação pelo nome `app`, no DNS interno. Por isso dá para escalar sem mudar a configuração:

```bash
docker compose up -d --scale app=3
curl -sI localhost:8080/api/filmes | grep X-Upstream   # mostra qual réplica respondeu
```

Para usar um domínio como o DuckDNS, aponte-o para o IP da máquina, inclua o nome em `server_name` e suba com `PORTA=80`.

## Fluxo de dados

1. **Data Lake:** guarda os arquivos como chegaram. O catálogo está no repositório. Os dados criados na aplicação são extraídos para `ingestao/app` a cada execução do ETL, em um volume do Docker.
2. **Data Warehouse (`dw`):** modelo estrela, com `fato_avaliacao`, `dim_filme` e `dim_usuario`. A tabela `log_carga` registra quantas linhas foram lidas e rejeitadas em cada carga, e por quê.
3. **Data Mart (`mart`):** visões `top10_por_genero`, `filmes_populares`, `nota_por_genero`, `nota_por_faixa_etaria` e `avaliacoes_por_pais`.

O ETL padroniza países e gêneros ("BR" e "brazil" viram "Brasil"), descarta linhas inválidas, remove duplicatas, une o mesmo filme vindo de fontes diferentes e mascara os nomes por causa da LGPD ("Maria Silva" vira "M*** S***"). A carga refaz o DW inteiro em uma transação, então rodar de novo não duplica nada.

### Sobre os dados

Os filmes são reais. **Os usuários e as avaliações são sintéticos**, gerados por `datalake/gerar_dados.py` com semente fixa e com erros propositais para o ETL tratar. Os resultados demonstram o fluxo e não refletem a opinião do público.

Com uma [chave gratuita do OMDb](https://www.omdbapi.com/apikey.aspx) em `OMDB_API_KEY` (veja `.env.example`), o ETL também busca a nota do IMDb de cada filme e grava em `dw.dim_filme.nota_imdb`.

### Perguntas respondidas

Resultados com os dados do repositório:

| Pergunta | Resposta |
|---|---|
| Quais os 5 filmes mais populares? | 2001: A Space Odyssey (158 avaliações), Superbad (97), The Shawshank Redemption (96), The Green Mile (79) e The Big Lebowski (79) |
| Qual gênero tem a melhor avaliação média? | Drama, com média 3,89 de 5 |
| Qual país assiste mais filmes? | Brasil, com 960 avaliações de 85 usuários |

A MovieFlix não registra visualizações, então "popular" e "assiste mais" são medidos pelo número de avaliações.

## CI/CD

A cada push na `main` e a cada pull request, o GitHub Actions:

1. roda os testes JUnit da aplicação e do ETL;
2. faz o build das imagens Docker;
3. sobe tudo com o Compose e roda `smoke-test.sh`, que cadastra e avalia um filme pelo Nginx, executa o ETL e confere se o dado chegou ao DW;
4. roda as consultas analíticas;
5. na `main`, publica [`pethoriano/movieflix-analytics`](https://hub.docker.com/r/pethoriano/movieflix-analytics) e [`pethoriano/movieflix-etl`](https://hub.docker.com/r/pethoriano/movieflix-etl) no Docker Hub, com as tags do commit e `latest`.

A publicação precisa dos secrets `DOCKERHUB_USER` e `DOCKERHUB_TOKEN` em **Settings > Secrets and variables > Actions**. Sem eles, o pipeline pula essa etapa e mostra um aviso.

## Decisões e limites

- A aplicação, o DW e o Data Mart usam o mesmo PostgreSQL, em schemas separados. Isso simplifica a demonstração; em produção, ficariam em bancos diferentes.
- A aplicação não tem login. É uma demonstração e não deve ser exposta na internet como está.
- A senha padrão do banco serve só para uso local. Troque-a em um arquivo `.env`.

## Testes locais

```bash
(cd app && mvn verify)     # precisa de Java 21 e Maven
(cd etl && mvn verify)
docker compose up -d --build && ./smoke-test.sh
```

O smoke test grava um filme e um usuário de teste no banco.
