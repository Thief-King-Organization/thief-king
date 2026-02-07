package com.example.thief_king.controller;

import com.example.thief_king.model.entity.Jugador;
import com.example.thief_king.mapper.JugadorMapper;
import com.example.thief_king.model.dto.ChangePasswordRequestDTO;
import com.example.thief_king.model.dto.ProfileResponse;
import com.example.thief_king.model.dto.UpdateProfileRequestDTO;
import com.example.thief_king.service.JugadorService; 
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/player")
public class JugadorController {

    private final JugadorService jugadorService;
    private final JugadorMapper jugadorMapper;

    public JugadorController(JugadorService jugadorService, JugadorMapper jugadorMapper) {
        this.jugadorService = jugadorService;
        this.jugadorMapper = jugadorMapper;
    }

    @GetMapping("/profile")
    public ResponseEntity<ProfileResponse> getProfile(Authentication authentication) {
        Jugador jugador = jugadorService.getJugadorByEmail(authentication.getName())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
            
        return ResponseEntity.ok(jugadorMapper.toProfileResponse(jugador));
    }

    @PutMapping("/profile")
    public ResponseEntity<ProfileResponse> updateProfile(
            Authentication authentication,
            @RequestBody @Valid UpdateProfileRequestDTO request) {
        
        ProfileResponse response = jugadorService.updateProfile(authentication.getName(), request);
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

}