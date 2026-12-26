package com.ada.movieflix;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDate;

/** Cada usuário tem no máximo uma avaliação por filme; avaliar de novo atualiza a nota. */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"filme_id", "usuario_id"}))
public class Avaliacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Filme filme;
    @ManyToOne(optional = false)
    private Usuario usuario;
    @Column(nullable = false)
    private Integer nota;
    @Column(nullable = false)
    private LocalDate data;

    protected Avaliacao() { }

    public Avaliacao(Filme filme, Usuario usuario) {
        this.filme = filme;
        this.usuario = usuario;
    }

    public void avaliar(int nota) {
        this.nota = nota;
        this.data = LocalDate.now();
    }

    public Long getId() { return id; }
    public Filme getFilme() { return filme; }
    public Usuario getUsuario() { return usuario; }
    public Integer getNota() { return nota; }
    public LocalDate getData() { return data; }
}
