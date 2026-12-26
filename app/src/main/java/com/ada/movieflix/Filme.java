package com.ada.movieflix;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Filme {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String titulo;
    @Column(nullable = false)
    private String genero;
    @Column(nullable = false)
    private Integer ano;

    protected Filme() { }

    public Filme(String titulo, String genero, Integer ano) {
        this.titulo = titulo;
        this.genero = genero;
        this.ano = ano;
    }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getGenero() { return genero; }
    public Integer getAno() { return ano; }
}
