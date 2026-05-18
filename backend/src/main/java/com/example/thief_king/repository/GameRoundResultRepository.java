package com.example.thief_king.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.thief_king.model.entity.partida.GameRoundResult;

public interface GameRoundResultRepository extends JpaRepository<GameRoundResult, Long> {
  
  List<GameRoundResult> findAllByGameIdOrderByRoundNumberAsc(Long gameId);

  void deleteByGameIdAndRoundNumber(Long gameId, Integer roundNumber);
}
