package com.example.thief_king.service.auth;

import static org.springframework.http.HttpStatus.UNAUTHORIZED;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.thief_king.mapper.JugadorMapper;
import com.example.thief_king.model.dto.AuthResponseDTO;
import com.example.thief_king.model.dto.LoginRequestDTO;
import com.example.thief_king.model.dto.ProfileResponseDTO;
import com.example.thief_king.model.dto.RegisterRequestDTO;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.service.player.PlayerService;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.CONFLICT;

@Service
public class AuthService {
  private final PlayerService jugadorService;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;
  private final JugadorMapper jugadorMapper;

  public AuthService(PlayerService jugadorService, PasswordEncoder passwordEncoder, JwtService jwtService,
      JugadorMapper jugadorMapper) {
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
        req.nombre().trim(),
        req.apellidos().trim(),
        email,
        hash,
        alias);

    jugadorService.save(jugador);
    Player saved = jugadorService.getJugadorByEmail(email).orElseThrow();
    return jugadorMapper.toProfileResponse(saved);
  }

  public AuthResponseDTO login(LoginRequestDTO req) {
    String identificador = req.identificador().trim();
    String password = req.password();

    Player jugador = (identificador.contains("@"))
        ? jugadorService.getJugadorByEmail(identificador.trim().toLowerCase())
            .orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED, "Credenciales inválidas."))
        : jugadorService.getJugadorByAlias(identificador)
            .orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED, "Credenciales inválidas."));

    if (!passwordEncoder.matches(password, jugador.getPassword())) {
      throw new ResponseStatusException(UNAUTHORIZED, "Credenciales inválidas.");
    }

    String token = jwtService.generateTokenFromEmail(jugador.getEmail());

    ProfileResponseDTO profile = jugadorMapper.toProfileResponse(jugador);

    return new AuthResponseDTO(token, profile);
  }
}
