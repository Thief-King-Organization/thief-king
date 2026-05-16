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
  private final PlayerService jugadorService;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;
  private final PlayerMapper jugadorMapper;

  public AuthService(PlayerService jugadorService, PasswordEncoder passwordEncoder, JwtService jwtService,
      PlayerMapper jugadorMapper) {
    this.jugadorService = jugadorService;
    this.passwordEncoder = passwordEncoder;
    this.jwtService = jwtService;
    this.jugadorMapper = jugadorMapper;
  }

  @Transactional
  public ProfileResponseDTO register(RegisterRequestDTO req) {
    String email = req.email().trim().toLowerCase();
    String alias = req.alias().trim();

    if (jugadorService.existsByEmail(email)) {
      throw new ResponseStatusException(CONFLICT, "El email ya está en uso.");
    }
    if (jugadorService.existsByAlias(alias)) {
      throw new ResponseStatusException(CONFLICT, "El alias ya está en uso.");
    }

    String hash = passwordEncoder.encode(req.password());

    Player jugador = new Player(
        null,
        req.name().trim(),
        req.surname().trim(),
        email,
        hash,
        alias);

    jugadorService.save(jugador);
    Player saved = jugadorService.getPlayerByEmail(email).orElseThrow();
    return jugadorMapper.toProfileResponse(saved);
  }

  public AuthResponseDTO login(LoginRequestDTO req) {
    String identificador = req.id().trim();
    String password = req.password();

    Player jugador = (identificador.contains("@"))
        ? jugadorService.getPlayerByEmail(identificador.trim().toLowerCase())
            .orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED, "Credenciales inválidas."))
        : jugadorService.getPlayerByAlias(identificador)
            .orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED, "Credenciales inválidas."));

    if (!passwordEncoder.matches(password, jugador.getPassword())) {
      throw new ResponseStatusException(UNAUTHORIZED, "Credenciales inválidas.");
    }

    String token = jwtService.generateTokenFromEmail(jugador.getEmail());

    ProfileResponseDTO profile = jugadorMapper.toProfileResponse(jugador);

    return new AuthResponseDTO(token, profile);
  }
}
