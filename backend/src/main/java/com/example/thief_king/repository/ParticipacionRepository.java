package com.example.thief_king.repository;

import com.example.thief_king.model.entity.lobby.Participacion;
import com.example.thief_king.model.entity.lobby.ParticipacionId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ParticipacionRepository extends JpaRepository<Participacion, ParticipacionId> {
  long countByPartidaId(Long partidaId);

  Participacion findFirstByPartidaId(Long partidaId);

  List<Participacion> findAllByPartidaId(Long partidaId);

  void deleteByPartidaId(Long partidaId);
}