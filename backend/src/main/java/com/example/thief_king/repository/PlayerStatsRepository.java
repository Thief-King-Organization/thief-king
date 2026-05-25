package com.example.thief_king.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.example.thief_king.model.entity.partida.GameResult;

@Repository
public interface PlayerStatsRepository extends JpaRepository<GameResult, Long> {

    Integer countByPlayerId(Integer playerId);

    Integer countByPlayerIdAndRanking(Integer playerId, Integer ranking);

    Optional<GameResult> findTopByPlayerIdOrderByFinalScoreDesc(Integer playerId);

    @Query("SELECT AVG(gr.finalScore) FROM GameResult gr WHERE gr.player.id = :playerId")
    Double findAverageScoreByPlayerId(Integer playerId);

    @Query("SELECT COUNT(gr) FROM GameResult gr WHERE gr.player.id = :playerId AND gr.ranking <= 3")
    Integer countPodiumsByPlayerId(Integer playerId);
  
}
