-- Consultas analíticas da MovieFlix. Para rodar:
--   docker compose exec db psql -U movieflix -d movieflix -f /sql/consultas.sql

\echo '1) Quais os 5 filmes mais populares? (mais avaliados)'
SELECT posicao, titulo, genero, avaliacoes, nota_media
FROM mart.filmes_populares
ORDER BY posicao
LIMIT 5;

\echo '2) Qual gênero tem a melhor avaliação média?'
SELECT genero, nota_media, avaliacoes
FROM mart.nota_por_genero
ORDER BY nota_media DESC;

\echo '3) Qual país assiste mais filmes? (cada avaliação conta como um filme assistido)'
SELECT pais, avaliacoes, usuarios
FROM mart.avaliacoes_por_pais
ORDER BY avaliacoes DESC;

\echo '4) Qual a nota média por faixa etária?'
SELECT faixa_etaria, nota_media, avaliacoes, usuarios
FROM mart.nota_por_faixa_etaria
ORDER BY faixa_etaria;

\echo '5) Top 3 de cada gênero (a visão guarda o top 10)'
SELECT genero, posicao, titulo, nota_media, avaliacoes
FROM mart.top10_por_genero
WHERE posicao <= 3
ORDER BY genero, posicao;

\echo '6) Como foram as últimas cargas? (metadados)'
SELECT * FROM dw.log_carga ORDER BY carga_id DESC LIMIT 5;
