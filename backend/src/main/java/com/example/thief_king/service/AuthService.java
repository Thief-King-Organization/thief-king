package com.example.thief_king.service;

import static org.springframework.http.HttpStatus.UNAUTHORIZED;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.thief_king.mapper.PlayerMapper;
import com.example.thief_king.model.dto.AuthResponseDTO;
import com.example.thief_king.model.dto.LoginRequestDTO;
import com.example.thief_king.model.dto.ProfileResponseDTO;
import com.example.thief_king.model.dto.RegisterRequestDTO;
import com.example.thief_king.model.entity.rol.Player;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.CONFLICT;

@Service
public class AuthService {
  private final PlayerService playerService;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;
  private final PlayerMapper playerMapper;

  public AuthService(PlayerService playerService, PasswordEncoder passwordEncoder, JwtService jwtService,
      PlayerMapper playerMapper) {
    this.playerService = playerService;
    this.passwordEncoder = passwordEncoder;
    this.jwtService = jwtService;
    this.playerMapper = playerMapper;
  }

  @Transactional
  public ProfileResponseDTO register(RegisterRequestDTO req) {
    String email = req.email().trim().toLowerCase();
    String alias = req.alias().trim();

    if (playerService.existsByEmail(email)) {
      throw new ResponseStatusException(CONFLICT, "El email ya está en uso.");
    }
    if (playerService.existsByAlias(alias)) {
      throw new ResponseStatusException(CONFLICT, "El alias ya está en uso.");
    }

    String hash = passwordEncoder.encode(req.password());

    Player player = new Player(
        null,
        req.name().trim(),
        req.surname().trim(),
        email,
        hash,
        alias);

    playerService.save(player);
    Player saved = playerService.getPlayerByEmail(email).orElseThrow();
    return playerMapper.toProfileResponse(saved);
  }

  public AuthResponseDTO login(LoginRequestDTO req) {
    String identifier = req.id().trim();
    String password = req.password();

    Player player = (identifier.contains("@"))
        ? playerService.getPlayerByEmail(identifier.trim().toLowerCase())
            .orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED, "Credenciales inválidas."))
        : playerService.getPlayerByAlias(identifier)
            .orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED, "Credenciales inválidas."));

    if (!passwordEncoder.matches(password, player.getPassword())) {
      throw new ResponseStatusException(UNAUTHORIZED, "Credenciales inválidas.");
    }

    String token = jwtService.generateTokenFromEmail(player.getEmail());

    ProfileResponseDTO profile = playerMapper.toProfileResponse(player);

    return new AuthResponseDTO(token, profile);
  }
}
