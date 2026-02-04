package com.example.thief_king.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.example.thief_king.model.dto.ProfileResponse;
import com.example.thief_king.model.entity.Jugador;
import com.example.thief_king.repository.JugadorRepository;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.CONFLICT;

import java.util.Optional;

@Service
public class JugadorService {
    private final JugadorRepository jugadorRepository;

    public JugadorService(JugadorRepository jugadorRepository) {
        this.jugadorRepository = jugadorRepository;
    }

    @Transactional(readOnly = true)
    public Optional<Jugador> getJugadorById(Integer id) {
        try {
            return jugadorRepository.findById(id);
        } catch (Exception e) {
            throw new ResponseStatusException(CONFLICT, "Error retrieving user by id", e);
        }
    }

    @Transactional
    public void save(Jugador jugador) {
        try {
            jugadorRepository.save(jugador);
        } catch (Exception e) {
            throw new ResponseStatusException(CONFLICT, "Error saving user", e);
        }
    }

    @Transactional(readOnly = true)
    public Optional<Jugador> getJugadorByEmail(String email) {
        try {
            return jugadorRepository.findByEmail(email);
        } catch (Exception e) {
            throw new ResponseStatusException(CONFLICT, "Error retrieving user by email", e);
        }
    }

    @Transactional(readOnly = true)
    public Optional<Jugador> getJugadorByAlias(String alias) {
        try {
            return jugadorRepository.findByAlias(alias);
        } catch (Exception e) {
            throw new ResponseStatusException(CONFLICT, "Error retrieving user by alias", e);
        }
    }

    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {
        try {
            return jugadorRepository.existsByEmail(email);
        } catch (Exception e) {
            throw new ResponseStatusException(CONFLICT, "Error checking existence by email", e);
        }
    }

    @Transactional(readOnly = true)
    public boolean existsByAlias(String alias) {
        try {
            return jugadorRepository.existsByAlias(alias);
        } catch (Exception e) {
            throw new ResponseStatusException(CONFLICT, "Error checking existence by alias", e);
        }
    }

    @Transactional(readOnly = true)
    public ProfileResponse getProfileByEmail(String email) {
        Jugador jugador = jugadorRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Ladrón no encontrado"
                ));

        return new ProfileResponse(
                jugador.getId(),
                jugador.getNombre(),
                jugador.getApellidos(),
                jugador.getEmail(),
                jugador.getAlias()
        );
    }
}
