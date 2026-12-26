package com.ada.movieflix.etl;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Limpa, padroniza, deduplica e pseudonimiza os dados brutos. Não acessa banco nem rede. */
final class Transformacao {

    record Filme(int id, String titulo, String genero, int ano, BigDecimal notaImdb) { }
    record Usuario(int id, String nome, int anoNascimento, String pais) { }
    record Avaliacao(int filmeId, int usuarioId, int nota, LocalDate data, String origem) { }
    record Resultado(List<Filme> filmes, List<Usuario> usuarios, List<Avaliacao> avaliacoes,
                     int linhasLidas, Map<String, Integer> rejeicoes) { }

    record Fonte(String nome, List<Map<String, String>> filmes, List<Map<String, String>> usuarios,
                 List<Map<String, String>> avaliacoes) {
        static Fonte ler(String nome, Path pasta) throws IOException {
            return new Fonte(nome, Csv.ler(pasta.resolve("movies.csv")),
                    Csv.ler(pasta.resolve("users.csv")), Csv.ler(pasta.resolve("ratings.csv")));
        }
    }

    private static final Map<String, String> PAISES = Map.of(
            "br", "Brasil", "brazil", "Brasil", "us", "Estados Unidos", "usa", "Estados Unidos",
            "eua", "Estados Unidos", "pt", "Portugal", "ar", "Argentina", "mx", "México", "mexico", "México");

    private static final Map<String, String> GENEROS = Map.of(
            "acao", "Ação", "comedia", "Comédia", "ficcao cientifica", "Ficção Científica",
            "ficção cientifica", "Ficção Científica", "sci-fi", "Ficção Científica", "animacao", "Animação");

    private final Map<String, Integer> rejeicoes = new TreeMap<>();
    private int linhasLidas;

    private Transformacao() { }

    static Resultado executar(List<Fonte> fontes, List<Map<String, String>> omdb) {
        return new Transformacao().transformar(fontes, omdb);
    }

    private Resultado transformar(List<Fonte> fontes, List<Map<String, String>> omdb) {
        var notasImdb = new HashMap<String, BigDecimal>();
        for (var linha : omdb) {
            BigDecimal nota = decimal(linha.get("imdb_rating")); // o OMDb envia "N/A" quando não há nota
            if (nota != null) notasImdb.put(linha.get("movie_id"), nota);
        }

        // O id de origem só é único dentro da própria fonte; o DW usa chaves próprias (surrogate keys).
        var chaveFilme = new HashMap<String, Integer>();
        var chaveUsuario = new HashMap<String, Integer>();
        var filmes = new LinkedHashMap<String, Filme>();
        var usuarios = new ArrayList<Usuario>();
        var avaliacoes = new LinkedHashMap<String, Avaliacao>();

        for (var fonte : fontes) {
            for (var l : fonte.filmes()) {
                linhasLidas++;
                Integer ano = inteiro(l.get("year"));
                if (vazio(l.get("title")) || vazio(l.get("genre")) || ano == null) {
                    rejeitar("filme incompleto");
                    continue;
                }
                String titulo = l.get("title").trim();
                // Mesmo título e ano em fontes diferentes é o mesmo filme.
                String identidade = titulo.toLowerCase(Locale.ROOT) + "|" + ano;
                var filme = filmes.computeIfAbsent(identidade, k -> new Filme(filmes.size() + 1, titulo,
                        padronizar(l.get("genre"), GENEROS), ano,
                        fonte.nome().equals("catalogo") ? notasImdb.get(l.get("movie_id")) : null));
                chaveFilme.put(fonte.nome() + l.get("movie_id").trim(), filme.id());
            }
            for (var l : fonte.usuarios()) {
                linhasLidas++;
                Integer ano = inteiro(l.get("birth_year"));
                if (vazio(l.get("name")) || vazio(l.get("country")) || ano == null) {
                    rejeitar("usuário incompleto");
                    continue;
                }
                String origem = fonte.nome() + l.get("user_id").trim();
                if (chaveUsuario.containsKey(origem)) {
                    rejeitar("usuário duplicado");
                    continue;
                }
                var usuario = new Usuario(usuarios.size() + 1, mascarar(l.get("name")), ano,
                        padronizar(l.get("country"), PAISES));
                usuarios.add(usuario);
                chaveUsuario.put(origem, usuario.id());
            }
            for (var l : fonte.avaliacoes()) {
                linhasLidas++;
                Integer nota = inteiro(l.get("rating"));
                LocalDate data = data(l.get("rated_at"));
                Integer filme = chaveFilme.get(fonte.nome() + l.get("movie_id").trim());
                Integer usuario = chaveUsuario.get(fonte.nome() + l.get("user_id").trim());
                if (nota == null || data == null) {
                    rejeitar("avaliação sem nota ou data");
                } else if (nota < 1 || nota > 5) {
                    rejeitar("nota fora da escala 1-5");
                } else if (filme == null || usuario == null) {
                    rejeitar("avaliação órfã");
                } else {
                    var nova = new Avaliacao(filme, usuario, nota, data, fonte.nome());
                    var anterior = avaliacoes.get(filme + "|" + usuario);
                    if (anterior != null) rejeitar("avaliação duplicada");
                    // Entre repetidas, vale a mais recente.
                    if (anterior == null || data.isAfter(anterior.data())) avaliacoes.put(filme + "|" + usuario, nova);
                }
            }
        }
        return new Resultado(List.copyOf(filmes.values()), usuarios, List.copyOf(avaliacoes.values()),
                linhasLidas, rejeicoes);
    }

    private void rejeitar(String motivo) {
        rejeicoes.merge(motivo, 1, Integer::sum);
    }

    static boolean vazio(String s) {
        return s == null || s.isBlank() || s.trim().equalsIgnoreCase("NULL");
    }

    static Integer inteiro(String s) {
        BigDecimal valor = decimal(s);
        try {
            return valor == null ? null : valor.intValueExact(); // "4.0" -> 4
        } catch (ArithmeticException e) {
            return null;
        }
    }

    private static BigDecimal decimal(String s) {
        try {
            return vazio(s) ? null : new BigDecimal(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static LocalDate data(String s) {
        try {
            return vazio(s) ? null : LocalDate.parse(s.trim().substring(0, Math.min(10, s.trim().length())));
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Usa o sinônimo conhecido ou, se não houver, só ajusta maiúsculas e minúsculas. */
    static String padronizar(String valor, Map<String, String> sinonimos) {
        String chave = valor.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        String conhecido = sinonimos.get(chave);
        if (conhecido != null) return conhecido;
        var sb = new StringBuilder();
        for (String palavra : chave.split(" ")) {
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(palavra.length() <= 2 && !sb.isEmpty() ? palavra
                    : palavra.substring(0, 1).toUpperCase(Locale.ROOT) + palavra.substring(1));
        }
        return sb.toString();
    }

    /** LGPD: "Maria Silva" -> "M*** S***". */
    static String mascarar(String nome) {
        var sb = new StringBuilder();
        for (String parte : nome.trim().split("\\s+")) {
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(parte, 0, parte.offsetByCodePoints(0, 1)).append("***");
        }
        return sb.toString();
    }
}
