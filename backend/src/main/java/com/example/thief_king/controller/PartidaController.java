package com.example.thief_king.controller;

import com.example.thief_king.model.dto.CrearPartidaDTO;
import com.example.thief_king.model.dto.JoinByCodeRequestDTO;
import com.example.thief_king.model.dto.JoinGameResponse;
import com.example.thief_king.model.dto.LobbyDTO;
import com.example.thief_king.model.dto.PublicGameDTO;
import com.example.thief_king.model.dto.game.HandDTO;
import com.example.thief_king.model.dto.game.TableStateDTO;
import com.example.thief_king.model.entity.partida.Partida;
import com.example.thief_king.service.PartidaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/games")
public class PartidaController {

  private final PartidaService partidaService;

  public PartidaController(PartidaService partidaService) {
    this.partidaService = partidaService;
  }

  @PostMapping
  public ResponseEntity<Map<String, Long>> crearPartida(
      Authentication authentication,
      @RequestBody @Valid CrearPartidaDTO dto) {

    Long partidaId = partidaService.crearPartida(authentication.getName(), dto);

    return ResponseEntity
        .created(URI.create("/api/games/" + partidaId))
        .body(Map.of("id", partidaId));
  }

  @GetMapping("/public")
  public ResponseEntity<List<PublicGameDTO>> findAllPublicGames() {
    return ResponseEntity.ok(partidaService.findAllPublicGamesInLobbyState());
  }

  @PostMapping("/{id}/join")
  public ResponseEntity<Void> unirseAPartida(
      Authentication authentication,
      @PathVariable Long id) {
    partidaService.unirseAPartidaPublica(authentication.getName(), id);
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/join-by-code")
  public ResponseEntity<JoinGameResponse> unirseAPartidaPrivada(
      Authentication authentication,
      @RequestBody @Valid JoinByCodeRequestDTO request) {
    Partida partida = partidaService.unirseAPartidaPrivada(authentication.getName(), request.codigo());
    return ResponseEntity.ok(new JoinGameResponse(partida.getId()));
  }

  @GetMapping("/{id}/lobby")
  public ResponseEntity<LobbyDTO> getLobby(@PathVariable Long id) {
    return ResponseEntity.ok(partidaService.getLobbyData(id));
  }

  @PostMapping("/{id}/leave")
  public ResponseEntity<Void> leaveGame(
      Authentication authentication,
      @PathVariable Long id) {
    partidaService.abandonarPartida(authentication.getName(), id);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/active")
  public ResponseEntity<Map<String, Long>> getActiveGame(Authentication authentication) {
    Long activeId = partidaService.getActiveGameId(authentication.getName());
    if (activeId == null) {
      return ResponseEntity.notFound().build();
    }
    return ResponseEntity.ok(Map.of("id", activeId));
  }

  @PostMapping("/{id}/start")
  public ResponseEntity<Void> startGame(
      Authentication authentication,
      @PathVariable Long id) {
    partidaService.iniciarPartida(authentication.getName(), id);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/{id}/hand")
  public ResponseEntity<HandDTO> getMyHand(
      Authentication authentication,
      @PathVariable Long id) {
    return ResponseEntity.ok(partidaService.getMyHand(authentication.getName(), id));
  }

  @GetMapping("/{id}/table-state")
  public ResponseEntity<TableStateDTO> getTableState(
      Authentication authentication,
      @PathVariable Long id
  ) {
    return ResponseEntity.ok(partidaService.getTableState(authentication.getName(), id));
  }

  @PostMapping("/{id}/next-round")
  public ResponseEntity<Void> nextRound(
      Authentication authentication,
      @PathVariable Long id) {
    partidaService.nextRound(authentication.getName(), id);
    return ResponseEntity.ok().build();
  }
}