package com.example.thief_king.service;

import static org.springframework.http.HttpStatus.UNAUTHORIZED;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.thief_king.mapper.JugadorMapper;
import com.example.thief_king.model.dto.AuthResponse;
import com.example.thief_king.model.dto.ChangePasswordRequestDTO;
import com.example.thief_king.model.dto.LoginRequestDTO;
import com.example.thief_king.model.dto.ProfileResponse;
import com.example.thief_king.model.dto.RegisterRequestDTO;
import com.example.thief_king.model.dto.UpdateProfileRequestDTO;
import com.example.thief_king.model.entity.Jugador;


import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.CONFLICT;

@Service
public class AuthService {
    private final JugadorService jugadorService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JugadorMapper jugadorMapper;



    public AuthService(JugadorService jugadorService, PasswordEncoder passwordEncoder, JwtService jwtService, JugadorMapper jugadorMapper) {
        this.jugadorService = jugadorService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.jugadorMapper = jugadorMapper;
    }

    @Transactional
    public ProfileResponse register(RegisterRequestDTO req) {
        String email = req.email().trim().toLowerCase();
        String alias = req.alias().trim();

        if (jugadorService.existsByEmail(email)) {
            throw new ResponseStatusException(CONFLICT, "El email ya está en uso.");
        }
        if (jugadorService.existsByAlias(alias)) {
            throw new ResponseStatusException(CONFLICT, "El alias ya está en uso.");
        }

        String hash = passwordEncoder.encode(req.password());

        Jugador jugador = new Jugador(
                null,
                req.nombre().trim(),
                req.apellidos().trim(),
                email,
                hash,
                alias
        );

        jugadorService.save(jugador);
        Jugador saved = jugadorService.getJugadorByEmail(email).orElseThrow();
        return jugadorMapper.toProfileResponse(saved);
    }

    public AuthResponse login(LoginRequestDTO req) {
        String identificador = req.identificador().trim();
        String password = req.password();
        
        Jugador jugador = (identificador.contains("@"))
            ? jugadorService.getJugadorByEmail(identificador.trim().toLowerCase())
                .orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED, "Credenciales inválidas."))
            : jugadorService.getJugadorByAlias(identificador)
                .orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED, "Credenciales inválidas."));

        if (!passwordEncoder.matches(password, jugador.getPassword())) {
            throw new ResponseStatusException(UNAUTHORIZED, "Credenciales inválidas.");
        }

        String token = jwtService.generateTokenFromEmail(jugador.getEmail());

        ProfileResponse profile = jugadorMapper.toProfileResponse(jugador);
        
        return new AuthResponse(token, profile);
    }

    @Transactional
    public ProfileResponse updateProfile(String emailActual, UpdateProfileRequestDTO request) {
        Jugador jugador = jugadorService.getJugadorByEmail(emailActual)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        if (request.email() != null && !request.email().equals(jugador.getEmail())) {
            if (jugadorService.existsByEmailAndIdNot(request.email(), jugador.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "El email ya está en uso por otro usuario.");
            }
            jugador.setEmail(request.email());
        }

        if (request.alias() != null && !request.alias().equals(jugador.getAlias())) {
            if (jugadorService.existsByAliasAndIdNot(request.alias(), jugador.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "El alias ya está en uso por otro usuario.");
            }
            jugador.setAlias(request.alias());
        }

        if (request.nombre() != null) jugador.setNombre(request.nombre());
        if (request.apellidos() != null) jugador.setApellidos(request.apellidos());

        jugadorService.save(jugador);
        Jugador actualizado = jugadorService.getJugadorByEmail(jugador.getEmail()).orElseThrow();
        return jugadorMapper.toProfileResponse(actualizado);
    }

    @Transactional
    public void changePassword(String email, ChangePasswordRequestDTO request) {
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Las contraseñas no coinciden.");
        }

        Jugador jugador = jugadorService.getJugadorByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));

        if (!passwordEncoder.matches(request.oldPassword(), jugador.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La contraseña actual es incorrecta.");
        }

        jugador.setPassword(passwordEncoder.encode(request.newPassword()));
        jugadorService.save(jugador);
    }
}
