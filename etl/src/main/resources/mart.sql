-- DATA MART: visões de negócio sobre o DW
CREATE SCHEMA IF NOT EXISTS mart;

-- Mínimo de 5 avaliações, para uma única nota 5 não liderar o ranking.
CREATE OR REPLACE VIEW mart.top10_por_genero AS
SELECT genero, posicao, titulo, nota_media, avaliacoes
FROM (
    SELECT f.genero, f.titulo,
           ROUND(AVG(a.nota), 2) AS nota_media,
           COUNT(*)              AS avaliacoes,
           ROW_NUMBER() OVER (PARTITION BY f.genero
                              ORDER BY AVG(a.nota) DESC, COUNT(*) DESC, f.titulo) AS posicao
    FROM dw.fato_avaliacao a
    JOIN dw.dim_filme f USING (filme_id)
    GROUP BY f.filme_id, f.genero, f.titulo
    HAVING COUNT(*) >= 5
) ranking
WHERE posicao <= 10;

CREATE OR REPLACE VIEW mart.filmes_populares AS
SELECT ROW_NUMBER() OVER (ORDER BY COUNT(*) DESC, AVG(a.nota) DESC, f.titulo) AS posicao,
       f.titulo, f.genero,
       COUNT(*)              AS avaliacoes,
       ROUND(AVG(a.nota), 2) AS nota_media
FROM dw.fato_avaliacao a
JOIN dw.dim_filme f USING (filme_id)
GROUP BY f.filme_id, f.titulo, f.genero;

CREATE OR REPLACE VIEW mart.nota_por_genero AS
SELECT f.genero,
       ROUND(AVG(a.nota), 2) AS nota_media,
       COUNT(*)              AS avaliacoes
FROM dw.fato_avaliacao a
JOIN dw.dim_filme f USING (filme_id)
GROUP BY f.genero;

-- Idade aproximada: ano atual menos ano de nascimento.
CREATE OR REPLACE VIEW mart.nota_por_faixa_etaria AS
SELECT faixa_etaria,
       ROUND(AVG(nota), 2)        AS nota_media,
       COUNT(*)                   AS avaliacoes,
       COUNT(DISTINCT usuario_id) AS usuarios
FROM (
    SELECT a.nota, a.usuario_id,
           CASE WHEN idade < 18 THEN '00-17'
                WHEN idade < 25 THEN '18-24'
                WHEN idade < 35 THEN '25-34'
                WHEN idade < 50 THEN '35-49'
                ELSE '50+' END AS faixa_etaria
    FROM dw.fato_avaliacao a
    JOIN (SELECT usuario_id, EXTRACT(YEAR FROM CURRENT_DATE)::INT - ano_nascimento AS idade
          FROM dw.dim_usuario) u USING (usuario_id)
) por_faixa
GROUP BY faixa_etaria;

CREATE OR REPLACE VIEW mart.avaliacoes_por_pais AS
SELECT u.pais,
       COUNT(*)                     AS avaliacoes,
       COUNT(DISTINCT a.usuario_id) AS usuarios,
       ROUND(AVG(a.nota), 2)        AS nota_media
FROM dw.fato_avaliacao a
JOIN dw.dim_usuario u USING (usuario_id)
GROUP BY u.pais;
