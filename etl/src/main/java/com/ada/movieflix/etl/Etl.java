package com.ada.movieflix.etl;

import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Lake (CSV) -> Data Warehouse (schema dw) -> Data Mart (visões no schema mart).
 * Com --dry-run, executa só Extract + Transform a partir dos arquivos já presentes no lake.
 */
public class Etl {

    public static void main(String[] args) throws Exception {
        boolean dryRun = List.of(args).contains("--dry-run");
        Path lake = Path.of(env("LAKE_DIR", "../datalake"));
        Path catalogo = lake.resolve("catalogo");
        Path app = lake.resolve("ingestao/app");
        Path omdb = lake.resolve("ingestao/omdb/omdb.csv");

        if (dryRun) {
            transformar(catalogo, app, omdb);
            return;
        }

        String chave = env("OMDB_API_KEY", "");
        if (!chave.isBlank()) {
            new OmdbIngestao("https://www.omdbapi.com/", chave).executar(catalogo.resolve("movies.csv"), omdb);
        }

        try (var cn = DriverManager.getConnection(
                env("DB_URL", "jdbc:postgresql://localhost:5432/movieflix"),
                env("DB_USER", "movieflix"), env("DB_PASSWORD", "movieflix"))) {
            AppIngestao.executar(cn, app);
            Carga.executar(cn, transformar(catalogo, app, omdb));
        }
    }

    private static Transformacao.Resultado transformar(Path catalogo, Path app, Path omdb) throws Exception {
        var fontes = new ArrayList<Transformacao.Fonte>();
        fontes.add(Transformacao.Fonte.ler("catalogo", catalogo));
        fontes.add(Transformacao.Fonte.ler("app", app));
        var resultado = Transformacao.executar(fontes, Csv.ler(omdb));
        System.out.printf("Transform: %d filmes, %d usuários, %d avaliações válidas%n",
                resultado.filmes().size(), resultado.usuarios().size(), resultado.avaliacoes().size());
        System.out.println("Linhas rejeitadas por motivo: " + resultado.rejeicoes());
        return resultado;
    }

    private static String env(String nome, String padrao) {
        String valor = System.getenv(nome);
        return valor == null || valor.isBlank() ? padrao : valor;
    }
}
