package com.example.thief_king.repository;

import com.example.thief_king.model.entity.lobby.Participation;
import com.example.thief_king.model.entity.lobby.ParticipationId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ParticipacionRepository extends JpaRepository<Participation, ParticipationId> {
  long countByPartidaId(Long partidaId);

  Participation findFirstByPartidaId(Long partidaId);

  List<Participation> findAllByPartidaId(Long partidaId);

  void deleteByPartidaId(Long partidaId);
}