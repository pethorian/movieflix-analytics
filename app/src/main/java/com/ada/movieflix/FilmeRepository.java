package com.ada.movieflix;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface FilmeRepository extends JpaRepository<Filme, Long> {

    record FilmeResumo(Long id, String titulo, String genero, Integer ano, Double notaMedia, Long avaliacoes) { }

    @Query("""
            select new com.ada.movieflix.FilmeRepository$FilmeResumo(
                f.id, f.titulo, f.genero, f.ano, avg(a.nota), count(a))
            from Filme f left join Avaliacao a on a.filme = f
            group by f.id, f.titulo, f.genero, f.ano
            order by f.titulo
            """)
    List<FilmeResumo> listarComMedia();
}
