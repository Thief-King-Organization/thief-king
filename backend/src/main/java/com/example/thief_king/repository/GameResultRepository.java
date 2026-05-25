package com.example.thief_king.repository;

import com.example.thief_king.model.entity.partida.GameResult;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public interface GameResultRepository extends JpaRepository<GameResult, Long> {

    @Query("SELECT gr FROM GameResult gr " +
            "JOIN FETCH gr.game g " +
            "LEFT JOIN FETCH g.participations " +
            "JOIN FETCH gr.player " +
            "WHERE gr.player.id = :playerId " +
            "ORDER BY gr.endDate DESC")
    List<GameResult> findByPlayerIdOrderByEndDateDesc(@Param("playerId") Integer playerId);

    @Query("SELECT gr FROM GameResult gr " +
            "JOIN FETCH gr.game g " +
            "LEFT JOIN FETCH g.participations " +
            "JOIN FETCH gr.player " +
            "WHERE gr.player.id = :playerId " +
            "AND gr.endDate BETWEEN :from AND :to " +
            "ORDER BY gr.endDate DESC")
    List<GameResult> findByPlayerIdAndEndDateBetweenOrderByEndDateDesc(
            @Param("playerId") Integer playerId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);
    List<GameResult> findByGameId(Long gameId);

    void deleteByGameId(Long gameId);

    @Query("SELECT gr FROM GameResult gr JOIN FETCH gr.game g JOIN FETCH gr.player WHERE g.id IN :gameIds " +
            "ORDER BY gr.endDate DESC, gr.ranking ASC")
    List<GameResult> findAllByGameIds(@Param("gameIds") Set<Long> gameIds);
}
