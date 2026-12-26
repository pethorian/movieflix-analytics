package com.ada.movieflix.etl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TransformacaoTest {

    private static Map<String, String> filme(String id, String titulo, String genero, String ano) {
        return Map.of("movie_id", id, "title", titulo, "genre", genero, "year", ano);
    }

    private static Map<String, String> usuario(String id, String nome, String ano, String pais) {
        return Map.of("user_id", id, "name", nome, "birth_year", ano, "country", pais);
    }

    private static Map<String, String> avaliacao(String usuario, String filme, String nota, String data) {
        return Map.of("user_id", usuario, "movie_id", filme, "rating", nota, "rated_at", data);
    }

    @Test
    void padronizaEPseudonimiza() {
        var r = Transformacao.executar(List.of(new Transformacao.Fonte("catalogo",
                List.of(filme("1", " Matrix ", "FICCAO CIENTIFICA", "1999")),
                List.of(usuario("1", "Maria Silva", "1990.0", "BR")),
                List.of(avaliacao("1", "1", "4.0", "2026-01-02 00:00:00")))),
                List.of(Map.of("movie_id", "1", "imdb_rating", "8.7")));

        assertEquals(new Transformacao.Filme(1, "Matrix", "Ficção Científica", 1999, new BigDecimal("8.7")),
                r.filmes().getFirst());
        assertEquals(new Transformacao.Usuario(1, "M*** S***", 1990, "Brasil"), r.usuarios().getFirst());
        assertEquals(new Transformacao.Avaliacao(1, 1, 4, LocalDate.of(2026, 1, 2), "catalogo"),
                r.avaliacoes().getFirst());
        assertEquals(Map.of(), r.rejeicoes());
    }

    @Test
    void rejeitaLinhasInvalidasEContaOMotivo() {
        var r = Transformacao.executar(List.of(new Transformacao.Fonte("catalogo",
                List.of(filme("1", "Matrix", "Ação", "1999"), filme("2", "Sem gênero", "NULL", "2000")),
                List.of(usuario("1", "Ana", "1990", "Brasil"), usuario("1", "Ana", "1990", "Brasil")),
                List.of(avaliacao("1", "1", "3", "2026-01-01"),
                        avaliacao("1", "1", "5", "2026-02-01"),
                        avaliacao("1", "1", "9", "2026-02-01"),
                        avaliacao("1", "1", "NULL", "2026-02-01"),
                        avaliacao("1", "1", "4", "ontem"),
                        avaliacao("7", "1", "4", "2026-02-01")))), List.of());

        assertEquals(1, r.avaliacoes().size());
        assertEquals(5, r.avaliacoes().getFirst().nota(), "vale a avaliação mais recente");
        assertEquals(Map.of("filme incompleto", 1, "usuário duplicado", 1, "avaliação duplicada", 1,
                "nota fora da escala 1-5", 1, "avaliação sem nota ou data", 2, "avaliação órfã", 1), r.rejeicoes());
        assertEquals(10, r.linhasLidas());
    }

    @Test
    void uneOMesmoFilmeDeFontesDiferentesSemMisturarUsuarios() {
        var catalogo = new Transformacao.Fonte("catalogo", List.of(filme("1", "Matrix", "Ação", "1999")),
                List.of(usuario("1", "Ana", "1990", "Brasil")), List.of(avaliacao("1", "1", "3", "2026-01-01")));
        var app = new Transformacao.Fonte("app", List.of(filme("8", "matrix", "Ação", "1999")),
                List.of(usuario("1", "Bia", "2000", "Portugal")), List.of(avaliacao("1", "8", "5", "2026-01-01")));

        var r = Transformacao.executar(List.of(catalogo, app), List.of());

        assertEquals(1, r.filmes().size());
        assertNull(r.filmes().getFirst().notaImdb());
        assertEquals(2, r.usuarios().size());
        assertEquals(2, r.avaliacoes().size());
    }

    @Test
    void processaOsArquivosDoRepositorio() throws Exception {
        var r = Transformacao.executar(
                List.of(Transformacao.Fonte.ler("catalogo", Path.of("../datalake/catalogo"))), List.of());

        assertEquals(List.of("Animação", "Ação", "Comédia", "Drama", "Ficção Científica", "Terror"),
                r.filmes().stream().map(Transformacao.Filme::genero).distinct().sorted().toList());
        assertEquals(List.of("Argentina", "Brasil", "Estados Unidos", "México", "Portugal"),
                r.usuarios().stream().map(Transformacao.Usuario::pais).distinct().sorted().toList());
    }
}
