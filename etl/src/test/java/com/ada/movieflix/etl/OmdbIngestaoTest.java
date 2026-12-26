package com.ada.movieflix.etl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.sun.net.httpserver.HttpServer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Usa um servidor HTTP local no lugar do OMDb, para não depender de rede nem de chave. */
class OmdbIngestaoTest {

    @TempDir Path pasta;
    private HttpServer servidor;
    private int status = 200;

    @BeforeEach
    void subir() throws Exception {
        servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        servidor.createContext("/", troca -> {
            byte[] corpo = (troca.getRequestURI().getQuery().contains("t=Matrix")
                    ? "{\"imdbID\":\"tt1\",\"imdbRating\":\"8.7\",\"imdbVotes\":\"2,000\",\"Response\":\"True\"}"
                    : "{\"Response\":\"False\"}").getBytes(StandardCharsets.UTF_8);
            troca.sendResponseHeaders(status, corpo.length);
            troca.getResponseBody().write(corpo);
            troca.close();
        });
        servidor.start();
        Files.writeString(pasta.resolve("movies.csv"),
                "movie_id,title,genre,year\n1,Matrix,Ação,1999\n2,Não existe,Drama,2000\n");
    }

    @AfterEach
    void parar() {
        servidor.stop(0);
    }

    private Path executar() throws Exception {
        Path destino = pasta.resolve("omdb/omdb.csv");
        new OmdbIngestao("http://localhost:" + servidor.getAddress().getPort() + "/", "chave")
                .executar(pasta.resolve("movies.csv"), destino);
        return destino;
    }

    @Test
    void gravaSoOsFilmesEncontrados() throws Exception {
        var linhas = Csv.ler(executar());
        assertEquals(1, linhas.size());
        assertEquals("8.7", linhas.getFirst().get("imdb_rating"));
        assertEquals("2,000", linhas.getFirst().get("imdb_votes"));
    }

    @Test
    void erroDaApiNaoInterrompeOEtl() throws Exception {
        status = 401;
        assertFalse(Files.exists(executar()));
    }
}
