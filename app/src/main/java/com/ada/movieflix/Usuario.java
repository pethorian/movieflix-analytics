package com.ada.movieflix;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String nome;
    @Column(nullable = false)
    private Integer anoNascimento;
    @Column(nullable = false)
    private String pais;

    protected Usuario() { }

    public Usuario(String nome, Integer anoNascimento, String pais) {
        this.nome = nome;
        this.anoNascimento = anoNascimento;
        this.pais = pais;
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public Integer getAnoNascimento() { return anoNascimento; }
    public String getPais() { return pais; }
}
