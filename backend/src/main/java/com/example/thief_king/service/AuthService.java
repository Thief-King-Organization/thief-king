package com.example.thief_king.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.thief_king.model.dto.ProfileResponse;
import com.example.thief_king.model.dto.RegisterRequestDTO;
import com.example.thief_king.model.entity.Jugador;
import com.example.thief_king.repository.JugadorRepository;

import org.springframework.transaction.annotation.Transactional;
@Service
public class AuthService {
    private final JugadorRepository jugadorRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(JugadorRepository jugadorRepository, PasswordEncoder passwordEncoder) {
        this.jugadorRepository = jugadorRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public ProfileResponse register(RegisterRequestDTO req) {
        String email = req.email().trim().toLowerCase();
        String alias = req.alias().trim();

        if (jugadorRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("EMAIL_EN_USO");
        }
        if (jugadorRepository.existsByAlias(alias)) {
            throw new IllegalArgumentException("ALIAS_EN_USO");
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

        Jugador saved = jugadorRepository.save(jugador);

        return new ProfileResponse(
                saved.getId(),
                saved.getNombre(),
                saved.getApellidos(),
                saved.getEmail(),
                saved.getAlias()
        );
    }
}
