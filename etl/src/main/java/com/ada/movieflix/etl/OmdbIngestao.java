package com.ada.movieflix.etl;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Busca a nota do IMDb de cada filme do catálogo na API do OMDb (opcional). */
final class OmdbIngestao {

    private final String url;
    private final String chave;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final ObjectMapper json = new ObjectMapper();

    OmdbIngestao(String url, String chave) {
        this.url = url;
        this.chave = chave;
    }

    /** Falha na API não derruba o ETL: o enriquecimento é opcional e o lake mantém o arquivo anterior. */
    void executar(Path filmes, Path destino) throws IOException, InterruptedException {
        var linhas = new ArrayList<Object[]>();
        try {
            for (var filme : Csv.ler(filmes)) {
                JsonNode r = buscar(filme.get("title").trim(), filme.get("year").trim());
                if ("True".equals(r.path("Response").asString(""))) {
                    linhas.add(new Object[] {filme.get("movie_id"), r.path("imdbID").asString(""),
                            r.path("imdbRating").asString(""), r.path("imdbVotes").asString("")});
                }
            }
        } catch (IOException e) {
            System.err.println("OMDb indisponível, seguindo sem atualizar: " + e.getMessage());
            return;
        }
        Csv.gravar(destino, new String[] {"movie_id", "imdb_id", "imdb_rating", "imdb_votes"}, linhas);
        System.out.println("Ingestão do OMDb: " + linhas.size() + " filmes");
    }

    private JsonNode buscar(String titulo, String ano) throws IOException, InterruptedException {
        var uri = URI.create(url + "?apikey=" + codificar(chave) + "&t=" + codificar(titulo) + "&y=" + codificar(ano));
        var requisicao = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(15)).build();
        var resposta = http.send(requisicao, HttpResponse.BodyHandlers.ofString());
        if (resposta.statusCode() != 200) throw new IOException("HTTP " + resposta.statusCode());
        return json.readTree(resposta.body());
    }

    private static String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }
}
