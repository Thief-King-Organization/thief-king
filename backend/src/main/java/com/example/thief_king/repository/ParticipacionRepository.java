package com.example.thief_king.repository;

import com.example.thief_king.model.entity.lobby.Participation;
import com.example.thief_king.model.entity.lobby.ParticipationId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ParticipacionRepository extends JpaRepository<Participation, ParticipationId> {
  long countByGameId(Long gameId);

  Participation findFirstByGameId(Long gameId);

  List<Participation> findAllByGameId(Long gameId);

  void deleteByGameId(Long gameId);

  @Query("SELECT COUNT(p) > 0 FROM Participation p WHERE p.player.email = :email AND p.game.id = :gameId")
  boolean existsPlayerInGame(@Param("email") String email, @Param("gameId") Long gameId);
}