package com.example.thief_king.repository;

import com.example.thief_king.model.entity.Jugador;
import com.example.thief_king.model.entity.Partida;
import com.example.thief_king.model.enums.EstadoPartida;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PartidaRepository extends JpaRepository<Partida, Long> {

  @Query("SELECT COUNT(p) > 0 FROM Participacion p " +
      "WHERE p.jugador.email = :email " +
      "AND p.partida.estado IN ('LOBBY', 'EN_CURSO')")
  boolean isJugadorInActiveGame(@Param("email") String email);

  @Query("SELECT p.partida.id FROM Participacion p " +
      "WHERE p.jugador.email = :email " +
      "AND p.partida.estado IN ('LOBBY', 'EN_CURSO')")
  Optional<Long> findActiveGameIdByEmail(@Param("email") String email);

  @Query("SELECT p FROM Partida p WHERE p.esPrivada = false")
  List<Partida> findAllPublicGames();

  @Query("SELECT p FROM Partida p WHERE p.codigo = :codigo")
  Optional<Partida> findByCodigo(@Param("codigo") String codigo);

  List<Partida> findByEstado(EstadoPartida estado);
}