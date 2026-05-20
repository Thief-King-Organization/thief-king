package com.example.thief_king.service.game.result;

import com.example.thief_king.model.dto.game.GameHistoryDTO;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameResult;
import com.example.thief_king.model.entity.records.PlayerOnGame;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.repository.GameResultRepository;
import com.example.thief_king.repository.PlayerRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class GameResultService {

    private final GameResultRepository gameResultRepository;
    private final PlayerRepository playerRepository;
    private final GameResultMapper gameResultMapper;

    public GameResultService(GameResultRepository gameResultRepository, PlayerRepository playerRepository, 
      GameResultMapper gameResultMapper) {
        this.gameResultRepository = gameResultRepository;
        this.playerRepository = playerRepository;
        this.gameResultMapper = gameResultMapper;
    }

    @Transactional
    public void persistResults(Game game, List<PlayerOnGame> players) {
        LocalDateTime now = LocalDateTime.now();

        List<PlayerOnGame> sorted = players.stream()
                .sorted(Comparator.comparingInt(PlayerOnGame::puntosTotales).reversed())
                .toList();

        List<GameResult> results = sorted.stream()
                .map(pog -> {
                    Player player = playerRepository.findById(pog.jugadorId())
                            .orElseThrow(() -> new IllegalArgumentException(
                                    "Player not found: " + pog.jugadorId()));

                    int ranking = sorted.indexOf(pog) + 1;

                    return GameResult.builder()
                            .game(game)
                            .player(player)
                            .finalScore(pog.puntosTotales())
                            .ranking(ranking)
                            .endDate(now)
                            .build();
                })
                .toList();

        gameResultRepository.saveAll(results);
    }

    @Transactional(readOnly = true)
    public List<GameHistoryDTO> getHistory(String email, LocalDateTime from, LocalDateTime to, String playerAlias) {
        Player player = playerRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Player not found: " + email));

        List<GameResult> myResults;

        if (from != null && to != null) {
            myResults = gameResultRepository
                    .findByPlayerIdAndEndDateBetweenOrderByEndDateDesc(
                            player.getId(), from, to);
        } else {
            myResults = gameResultRepository
                    .findByPlayerIdOrderByEndDateDesc(player.getId());
        }

        Set<Long> gameIds = myResults.stream()
            .map(r -> r.getGame().getId())
            .collect(Collectors.toSet());

        if (gameIds.isEmpty()) {
            return List.of();
        }

        List<GameResult> allResults = gameResultRepository.findAllByGameIds(gameIds);

        if (playerAlias != null && !playerAlias.isBlank()) {
            String aliasLower = playerAlias.toLowerCase();

            Set<Long> matchingGameIds = allResults.stream()
                    .filter(r -> r.getPlayer().getAlias().toLowerCase().contains(aliasLower))
                    .map(r -> r.getGame().getId())
                    .collect(Collectors.toSet());

            allResults = allResults.stream()
                    .filter(r -> matchingGameIds.contains(r.getGame().getId()))
                    .toList();
        }

        return gameResultMapper.toHistoryDTOs(allResults, player.getId());
    }
}
