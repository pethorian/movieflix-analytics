package com.ada.movieflix;

import com.ada.movieflix.FilmeRepository.FilmeResumo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public class MovieflixController {

    record NovoFilme(@NotBlank @Size(max = 200) String titulo,
                     @NotBlank @Size(max = 50) String genero,
                     @NotNull @Min(1888) @Max(2100) Integer ano) { }

    record NovoUsuario(@NotBlank @Size(max = 100) String nome,
                       @NotNull @Min(1900) @Max(2100) Integer anoNascimento,
                       @NotBlank @Size(max = 60) String pais) { }

    record NovaAvaliacao(@NotNull Long usuarioId, @NotNull @Min(1) @Max(5) Integer nota) { }

    record AvaliacaoResposta(Long filmeId, Long usuarioId, Integer nota) { }

    private final FilmeRepository filmes;
    private final UsuarioRepository usuarios;
    private final AvaliacaoRepository avaliacoes;

    public MovieflixController(FilmeRepository filmes, UsuarioRepository usuarios, AvaliacaoRepository avaliacoes) {
        this.filmes = filmes;
        this.usuarios = usuarios;
        this.avaliacoes = avaliacoes;
    }

    @GetMapping("/filmes")
    public List<FilmeResumo> listarFilmes() {
        return filmes.listarComMedia();
    }

    @PostMapping("/filmes")
    @ResponseStatus(HttpStatus.CREATED)
    public Filme cadastrarFilme(@Valid @RequestBody NovoFilme novo) {
        return filmes.save(new Filme(novo.titulo().trim(), novo.genero().trim(), novo.ano()));
    }

    @GetMapping("/usuarios")
    public List<Usuario> listarUsuarios() {
        return usuarios.findAll();
    }

    @PostMapping("/usuarios")
    @ResponseStatus(HttpStatus.CREATED)
    public Usuario cadastrarUsuario(@Valid @RequestBody NovoUsuario novo) {
        return usuarios.save(new Usuario(novo.nome().trim(), novo.anoNascimento(), novo.pais().trim()));
    }

    @PostMapping("/filmes/{filmeId}/avaliacoes")
    @ResponseStatus(HttpStatus.CREATED)
    public AvaliacaoResposta avaliar(@PathVariable Long filmeId, @Valid @RequestBody NovaAvaliacao nova) {
        var filme = filmes.findById(filmeId).orElseThrow(() -> naoEncontrado("Filme"));
        var usuario = usuarios.findById(nova.usuarioId()).orElseThrow(() -> naoEncontrado("Usuário"));
        var avaliacao = avaliacoes.findByFilmeIdAndUsuarioId(filmeId, nova.usuarioId())
                .orElseGet(() -> new Avaliacao(filme, usuario));
        avaliacao.avaliar(nova.nota());
        avaliacoes.save(avaliacao);
        return new AvaliacaoResposta(filmeId, usuario.getId(), avaliacao.getNota());
    }

    private static ResponseStatusException naoEncontrado(String recurso) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, recurso + " não encontrado");
    }
}
