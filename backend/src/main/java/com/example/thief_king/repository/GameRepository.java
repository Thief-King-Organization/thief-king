package com.example.thief_king.repository;

import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.enums.GameStateEnum;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GameRepository extends JpaRepository<Game, Long> {

  @Query("SELECT COUNT(p) > 0 FROM Participation p " +
      "WHERE p.player.email = :email " +
      "AND p.game.estado IN ('LOBBY', 'IN_PROGRESS')")
  boolean isJugadorInActiveGame(@Param("email") String email);

  @Query("SELECT p.game.id FROM Participation p " +
      "WHERE p.player.email = :email " +
      "AND p.game.estado IN ('LOBBY', 'IN_PROGRESS')")
  Optional<Long> findActiveGameIdByEmail(@Param("email") String email);

  @Query("SELECT g FROM Game g WHERE g.isPrivate = false AND g.state = 'LOBBY'")
  List<Game> findAllPublicGamesInLobbyState();

  @Query("SELECT g FROM Game g WHERE g.code = :code")
  Optional<Game> findByCodigo(@Param("code") String code);

  List<Game> findByEstado(GameStateEnum state);
}