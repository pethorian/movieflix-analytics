package com.ada.movieflix;

import java.util.List;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Lê apenas as visões do Data Mart; nunca as tabelas do DW. */
@RestController
public class InsightsController {

    private final JdbcTemplate jdbc;

    public InsightsController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/api/insights")
    public Map<String, List<Map<String, Object>>> insights() {
        try {
            return Map.of(
                    "maisPopulares", jdbc.queryForList(
                            "SELECT titulo, avaliacoes, nota_media FROM mart.filmes_populares ORDER BY posicao LIMIT 5"),
                    "generos", jdbc.queryForList(
                            "SELECT genero, nota_media, avaliacoes FROM mart.nota_por_genero ORDER BY nota_media DESC"),
                    "faixasEtarias", jdbc.queryForList(
                            "SELECT faixa_etaria, nota_media, avaliacoes FROM mart.nota_por_faixa_etaria ORDER BY faixa_etaria"),
                    "paises", jdbc.queryForList(
                            "SELECT pais, avaliacoes, usuarios FROM mart.avaliacoes_por_pais ORDER BY avaliacoes DESC"),
                    "topPorGenero", jdbc.queryForList(
                            "SELECT genero, posicao, titulo, nota_media, avaliacoes FROM mart.top10_por_genero ORDER BY genero, posicao"));
        } catch (DataAccessException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Data Mart indisponível. Rode o ETL.", e);
        }
    }
}
