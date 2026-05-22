package com.example.thief_king.controller;

import com.example.thief_king.model.dto.CrearPartidaDTO;
import com.example.thief_king.model.dto.JoinByCodeRequestDTO;
import com.example.thief_king.model.dto.JoinGameResponse;
import com.example.thief_king.model.dto.LobbyDTO;
import com.example.thief_king.model.dto.PublicGameDTO;
import com.example.thief_king.model.dto.game.BetDTO;
import com.example.thief_king.model.dto.game.FinalRankingDTO;
import com.example.thief_king.model.dto.game.HandDTO;
import com.example.thief_king.model.dto.game.PlayCardDTO;
import com.example.thief_king.model.dto.game.TableStateDTO;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.service.game.GameService;
import com.example.thief_king.service.game.GameStateManager;
import com.example.thief_king.service.game.bet.BetService;
import com.example.thief_king.service.game.leave.LeaveGameService;
import com.example.thief_king.service.game.play.PlayService;
import com.example.thief_king.service.game.ranking.RankingService;
import com.example.thief_king.service.game.round.RoundSummaryService;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/games")
public class GameController {

  private final GameService gameService;
  private final BetService betService;
  private final LeaveGameService leaveGameService;
  private final PlayService playService;
  private final RoundSummaryService roundSummaryService;
  private final RankingService rankingService;
  private final GameStateManager gameStateManager;

  public GameController(GameService gameService, BetService betService, LeaveGameService leaveGameService,
    PlayService playService, RoundSummaryService roundSummaryService, RankingService rankingService,
    GameStateManager gameStateManager) {
      this.gameService = gameService;
      this.betService = betService;
      this.leaveGameService = leaveGameService;
      this.playService = playService;
      this.roundSummaryService = roundSummaryService;
      this.rankingService = rankingService;
      this.gameStateManager = gameStateManager;
  }

  @PostMapping
  public ResponseEntity<Map<String, Long>> crearPartida(
      Authentication authentication,
      @RequestBody @Valid CrearPartidaDTO dto) {

    Long partidaId = gameService.crearPartida(authentication.getName(), dto);

    return ResponseEntity
        .created(URI.create("/api/games/" + partidaId))
        .body(Map.of("id", partidaId));
  }

  @GetMapping("/public")
  public ResponseEntity<List<PublicGameDTO>> findAllPublicGames() {
    return ResponseEntity.ok(gameService.findAllPublicGamesInLobbyState());
  }

  @PostMapping("/{id}/join")
  public ResponseEntity<Void> unirseAPartida(
      Authentication authentication,
      @PathVariable Long id) {
    gameService.unirseAPartidaPublica(authentication.getName(), id);
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/join-by-code")
  public ResponseEntity<JoinGameResponse> unirseAPartidaPrivada(
      Authentication authentication,
      @RequestBody @Valid JoinByCodeRequestDTO request) {
    Game partida = gameService.unirseAPartidaPrivada(authentication.getName(), request.codigo());
    return ResponseEntity.ok(new JoinGameResponse(partida.getId()));
  }

  @GetMapping("/{id}/lobby")
  public ResponseEntity<LobbyDTO> getLobby(@PathVariable Long id) {
    return ResponseEntity.ok(gameService.getLobbyData(id));
  }

  @PostMapping("/{id}/leave_lobby")
  public ResponseEntity<Void> leaveLobby(
      Authentication authentication,
      @PathVariable Long id) {
    gameService.leaveLobby(authentication.getName(), id);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/active")
  public ResponseEntity<Map<String, Long>> getActiveGame(Authentication authentication) {
    Long activeId = gameService.getActiveGameId(authentication.getName());
    if (activeId == null) {
      return ResponseEntity.notFound().build();
    }
    return ResponseEntity.ok(Map.of("id", activeId));
  }

  @PostMapping("/{id}/start")
  public ResponseEntity<Void> startGame(
      Authentication authentication,
      @PathVariable Long id) {
    gameService.startGame(authentication.getName(), id);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/{id}/hand")
  public ResponseEntity<HandDTO> getMyHand(
      Authentication authentication,
      @PathVariable Long id) {
    return ResponseEntity.ok(gameService.getMyHand(authentication.getName(), id));
  }

  @GetMapping("/{id}/table-state")
  public ResponseEntity<TableStateDTO> getTableState(
      Authentication authentication,
      @PathVariable Long id
  ) {
    return ResponseEntity.ok(gameService.getTableState(authentication.getName(), id));
  }

  @PostMapping("/{id}/next-round")
  public ResponseEntity<Void> nextRound(
      @PathVariable Long id) {
    gameService.nextRound(id);
    return ResponseEntity.ok().build();
  }

  @PostMapping("/{id}/bet")
  public ResponseEntity<Void> makeBet(
      Authentication authentication,
      @PathVariable Long id,
      @RequestBody Map<String, Integer> body
  ) {
    if (!body.containsKey("bet")) {
      return ResponseEntity.badRequest().build();
    }
    int betAmount = body.get("bet");
    betService.makeBet(authentication.getName(), id, new BetDTO(betAmount));
    return ResponseEntity.ok().build();
  }

  @PostMapping("/{id}/play-card")
  public ResponseEntity<Void> playCard(
      Authentication authentication,
      @PathVariable Long id,
      @RequestBody PlayCardDTO dto
  ) {
    
    playService.playCard(authentication.getName(), id, dto.cardId(), dto.gataLadronaMode());
    return ResponseEntity.ok().build();
  }

  @PostMapping("/{id}/round-summary/ack")
  public ResponseEntity<Void> acknowledgeRoundSummary(
      Authentication authentication,
      @PathVariable Long id
  ) {
    roundSummaryService.acknowledgeSummary(authentication.getName(), id);
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/{id}/leave_game")
  public ResponseEntity<Void> leaveGame(
      Authentication authentication,
      @PathVariable Long id) {
    leaveGameService.leaveGame(authentication.getName(), id);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/{id}/ranking")
  public ResponseEntity<FinalRankingDTO> getFinalRanking(
      Authentication authentication,
      @PathVariable Long id
    ) {
      return ResponseEntity.ok(rankingService.getFinalRanking(authentication.getName(), id));
  }

  @PostMapping("/{id}/finish")
  public ResponseEntity<Void> finishGame(
      Authentication authentication,
      @PathVariable Long id) {
    Game game = gameService.findById(id);
    GameState gameState = gameStateManager.getGameState(id);
    gameStateManager.finishGame(game, gameState);
    return ResponseEntity.noContent().build();
  }
}