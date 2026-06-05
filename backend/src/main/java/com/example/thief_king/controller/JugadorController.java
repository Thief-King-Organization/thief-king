package com.example.thief_king.controller;

import com.example.thief_king.model.dto.game.GameHistoryDTO;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.service.player.PlayerService;
import com.example.thief_king.service.player.stats.PlayerStatsService;
import com.example.thief_king.mapper.JugadorMapper;
import com.example.thief_king.model.dto.ChangePasswordRequestDTO;
import com.example.thief_king.model.dto.ProfileResponseDTO;
import com.example.thief_king.model.dto.UpdateProfileRequestDTO;
import com.example.thief_king.service.game.result.GameResultService;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/api/player")
public class JugadorController {

    private final PlayerService jugadorService;
    private final JugadorMapper jugadorMapper;
    private final GameResultService gameResultService;
    private final PlayerStatsService playerStatsService;

    public JugadorController(PlayerService jugadorService, JugadorMapper jugadorMapper, GameResultService gameResultService, 
      PlayerStatsService playerStatsService) {
        this.jugadorService = jugadorService;
        this.jugadorMapper = jugadorMapper;
        this.gameResultService = gameResultService;
        this.playerStatsService = playerStatsService;
    }

    @GetMapping("/profile")
    public ResponseEntity<ProfileResponseDTO> getProfile(Authentication authentication) {
        Player jugador = jugadorService.getJugadorByEmail(authentication.getName())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
            
        return ResponseEntity.ok(jugadorMapper.toProfileResponse(jugador));
    }

    @PutMapping("/profile")
    public ResponseEntity<ProfileResponseDTO> updateProfile(
            Authentication authentication,
            @RequestBody @Valid UpdateProfileRequestDTO request) {
        
        ProfileResponseDTO response = jugadorService.updateProfile(authentication.getName(), request);
        return ResponseEntity.ok(response);
    }
    
    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(
            Authentication authentication,
            @RequestBody @Valid ChangePasswordRequestDTO request) {
        
        jugadorService.changePassword(authentication.getName(), request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> deleteAccount(Authentication authentication) {
        jugadorService.deleteByEmail(authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/games/history")
    public ResponseEntity<List<GameHistoryDTO>> getHistory(
            Authentication authentication,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String playerAlias) {

        LocalDateTime fromDateTime = from != null ? from.atStartOfDay() : null;
        LocalDateTime toDateTime = to != null ? to.atTime(LocalTime.MAX) : null;

        List<GameHistoryDTO> history = gameResultService.getHistory(
                authentication.getName(), fromDateTime, toDateTime, playerAlias);

        return ResponseEntity.ok(history);
    }

    @GetMapping("/stats")
    public ResponseEntity<?> getStats(Authentication authentication) {
        return ResponseEntity.ok(playerStatsService.getStats(authentication.getName()));
    }


}