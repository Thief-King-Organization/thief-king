package com.example.thief_king.repository;

import com.example.thief_king.model.entity.lobby.Participation;
import com.example.thief_king.model.entity.lobby.ParticipationId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ParticipationRepository extends JpaRepository<Participation, ParticipationId> {
  long countByGameId(Long gameId);

  Participation findFirstByGameId(Long gameId);

  List<Participation> findAllByGameId(Long gameId);

  void deleteByGameId(Long gameId);
}