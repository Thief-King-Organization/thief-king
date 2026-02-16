package com.example.thief_king.controller;

import com.example.thief_king.model.dto.CrearPartidaDTO;
import com.example.thief_king.model.dto.PublicGameDTO;
import com.example.thief_king.model.entity.Partida;
import com.example.thief_king.service.GameEventPublisher;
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
        return ResponseEntity.ok(partidaService.findAllPublicGames());
    }
}