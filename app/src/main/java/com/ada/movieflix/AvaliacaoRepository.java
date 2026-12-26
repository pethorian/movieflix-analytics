package com.ada.movieflix;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AvaliacaoRepository extends JpaRepository<Avaliacao, Long> {
    Optional<Avaliacao> findByFilmeIdAndUsuarioId(Long filmeId, Long usuarioId);
}
