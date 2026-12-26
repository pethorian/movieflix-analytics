package com.ada.movieflix.etl;

import java.nio.file.Path;
import java.sql.Connection;
import java.util.ArrayList;

/** Copia os dados gerados na aplicação para o Data Lake, em CSV e sem tratamento. */
final class AppIngestao {

    private AppIngestao() { }

    static void executar(Connection cn, Path destino) throws Exception {
        try (var st = cn.createStatement();
             var rs = st.executeQuery("SELECT to_regclass('public.avaliacao') IS NOT NULL")) {
            rs.next();
            if (!rs.getBoolean(1)) {
                System.out.println("Ingestão: a aplicação ainda não criou suas tabelas");
                return;
            }
        }
        exportar(cn, "SELECT id, titulo, genero, ano FROM public.filme ORDER BY id",
                destino.resolve("movies.csv"), "movie_id", "title", "genre", "year");
        exportar(cn, "SELECT id, nome, ano_nascimento, pais FROM public.usuario ORDER BY id",
                destino.resolve("users.csv"), "user_id", "name", "birth_year", "country");
        exportar(cn, "SELECT usuario_id, filme_id, nota, data FROM public.avaliacao ORDER BY id",
                destino.resolve("ratings.csv"), "user_id", "movie_id", "rating", "rated_at");
    }

    private static void exportar(Connection cn, String sql, Path arquivo, String... cabecalho) throws Exception {
        var linhas = new ArrayList<Object[]>();
        try (var st = cn.createStatement(); var rs = st.executeQuery(sql)) {
            while (rs.next()) {
                var linha = new Object[cabecalho.length];
                for (int i = 0; i < linha.length; i++) linha[i] = rs.getObject(i + 1);
                linhas.add(linha);
            }
        }
        Csv.gravar(arquivo, cabecalho, linhas);
        System.out.println("Ingestão da aplicação: " + linhas.size() + " linhas em " + arquivo);
    }
}
