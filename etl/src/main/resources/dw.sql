-- DATA WAREHOUSE: modelo estrela com dados tratados
CREATE SCHEMA IF NOT EXISTS dw;

CREATE TABLE IF NOT EXISTS dw.dim_filme (
    filme_id  INT PRIMARY KEY,
    titulo    TEXT NOT NULL,
    genero    TEXT NOT NULL,
    ano       INT  NOT NULL,
    nota_imdb NUMERIC(3,1)            -- preenchida só quando há OMDB_API_KEY
);

CREATE TABLE IF NOT EXISTS dw.dim_usuario (
    usuario_id     INT PRIMARY KEY,
    nome           TEXT NOT NULL,     -- pseudonimizado (LGPD)
    ano_nascimento INT  NOT NULL,
    pais           TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS dw.fato_avaliacao (
    filme_id   INT  NOT NULL REFERENCES dw.dim_filme,
    usuario_id INT  NOT NULL REFERENCES dw.dim_usuario,
    nota       INT  NOT NULL CHECK (nota BETWEEN 1 AND 5),
    data       DATE NOT NULL,
    origem     TEXT NOT NULL,         -- catalogo ou app
    PRIMARY KEY (filme_id, usuario_id)
);

-- Metadados: histórico das cargas
CREATE TABLE IF NOT EXISTS dw.log_carga (
    carga_id              INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    executada_em          TIMESTAMPTZ NOT NULL DEFAULT now(),
    linhas_lidas          INT  NOT NULL,
    avaliacoes_carregadas INT  NOT NULL,
    linhas_rejeitadas     INT  NOT NULL,
    motivos               TEXT NOT NULL
);
