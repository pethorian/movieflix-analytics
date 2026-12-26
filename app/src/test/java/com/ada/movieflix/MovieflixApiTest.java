package com.ada.movieflix;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MovieflixApiTest {

    @Autowired MockMvc mvc;
    @Autowired FilmeRepository filmes;
    @Autowired UsuarioRepository usuarios;

    private ResultActions enviar(String url, String json) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void cadastraEListaFilme() throws Exception {
        enviar("/api/filmes", """
                {"titulo":"Central do Brasil","genero":"Drama","ano":1998}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber());

        mvc.perform(get("/api/filmes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].titulo", hasItem("Central do Brasil")));
    }

    @Test
    void recusaFilmeSemTitulo() throws Exception {
        enviar("/api/filmes", """
                {"titulo":" ","genero":"Drama","ano":1998}""").andExpect(status().isBadRequest());
    }

    @Test
    void avaliarDeNovoAtualizaANota() throws Exception {
        var filme = filmes.save(new Filme("Cidade de Deus", "Crime", 2002));
        var usuario = usuarios.save(new Usuario("Ana", 1990, "Brasil"));
        var url = "/api/filmes/" + filme.getId() + "/avaliacoes";

        enviar(url, "{\"usuarioId\":%d,\"nota\":2}".formatted(usuario.getId())).andExpect(status().isCreated());
        enviar(url, "{\"usuarioId\":%d,\"nota\":5}".formatted(usuario.getId())).andExpect(status().isCreated());

        mvc.perform(get("/api/filmes"))
                .andExpect(jsonPath("$[0].notaMedia").value(5.0))
                .andExpect(jsonPath("$[0].avaliacoes").value(1));
    }

    @Test
    void recusaNotaForaDaEscala() throws Exception {
        var filme = filmes.save(new Filme("Cidade de Deus", "Crime", 2002));
        var usuario = usuarios.save(new Usuario("Ana", 1990, "Brasil"));
        enviar("/api/filmes/" + filme.getId() + "/avaliacoes",
                "{\"usuarioId\":%d,\"nota\":6}".formatted(usuario.getId())).andExpect(status().isBadRequest());
    }

    @Test
    void avaliarFilmeInexistenteRetorna404() throws Exception {
        enviar("/api/filmes/999999/avaliacoes", "{\"usuarioId\":1,\"nota\":4}").andExpect(status().isNotFound());
    }

    @Test
    void insightsSemDataMartRetorna503() throws Exception {
        mvc.perform(get("/api/insights")).andExpect(status().isServiceUnavailable());
    }

    @Test
    void healthResponde() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }
}
