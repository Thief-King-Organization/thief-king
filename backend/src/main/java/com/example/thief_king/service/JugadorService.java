package com.example.thief_king.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.example.thief_king.mapper.JugadorMapper;
import com.example.thief_king.model.dto.ChangePasswordRequestDTO;
import com.example.thief_king.model.dto.ProfileResponseDTO;
import com.example.thief_king.model.dto.UpdateProfileRequestDTO;
import com.example.thief_king.model.entity.rol.Jugador;
import com.example.thief_king.repository.JugadorRepository;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.springframework.http.HttpStatus.CONFLICT;

import java.util.Optional;

@Service
public class JugadorService {
    private final JugadorRepository jugadorRepository;
    private final PasswordEncoder passwordEncoder;
    private final JugadorMapper jugadorMapper;

    public JugadorService(JugadorRepository jugadorRepository, PasswordEncoder passwordEncoder, JugadorMapper jugadorMapper) {
        this.jugadorRepository = jugadorRepository;
        this.passwordEncoder = passwordEncoder;
        this.jugadorMapper = jugadorMapper;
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
    public ProfileResponseDTO getProfileByEmail(String email) {
        Jugador jugador = jugadorRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Ladrón no encontrado"
                ));

        return jugadorMapper.toProfileResponse(jugador);
    }

    @Transactional(readOnly = true)
    public boolean existsByEmailAndIdNot(String email, Integer id) {
        try {
            return jugadorRepository.existsByEmailAndIdNot(email, id);
        } catch (Exception e) {
            throw new ResponseStatusException(CONFLICT, "Error checking existence by email and id", e);
        }
    }

    @Transactional(readOnly = true)
    public boolean existsByAliasAndIdNot(String alias, Integer id) {
        try {
            return jugadorRepository.existsByAliasAndIdNot(alias, id);
        } catch (Exception e) {
            throw new ResponseStatusException(CONFLICT, "Error checking existence by alias and id", e);
        }
    }

    @Transactional
    public ProfileResponseDTO updateProfile(String emailActual, UpdateProfileRequestDTO request) {
        Jugador jugador = jugadorRepository.findByEmail(emailActual)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        if (request.email() != null && !request.email().equals(jugador.getEmail())) {
            if (jugadorRepository.existsByEmailAndIdNot(request.email(), jugador.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "El email ya está en uso por otro usuario.");
            }
            jugador.setEmail(request.email());
        }

        if (request.alias() != null && !request.alias().equals(jugador.getAlias())) {
            if (jugadorRepository.existsByAliasAndIdNot(request.alias(), jugador.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "El alias ya está en uso por otro usuario.");
            }
            jugador.setAlias(request.alias());
        }

        if (request.nombre() != null) jugador.setNombre(request.nombre());
        if (request.apellidos() != null) jugador.setApellidos(request.apellidos());

        jugadorRepository.save(jugador);
        
        return jugadorMapper.toProfileResponse(jugador);
    }

    @Transactional
    public void changePassword(String email, ChangePasswordRequestDTO request) {
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Las contraseñas no coinciden.");
        }

        Jugador jugador = jugadorRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));

        if (!passwordEncoder.matches(request.oldPassword(), jugador.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La contraseña actual es incorrecta.");
        }

        jugador.setPassword(passwordEncoder.encode(request.newPassword()));
        jugadorRepository.save(jugador);
    }

    @Transactional
    public void deleteByEmail(String email) {
        Jugador jugador = jugadorRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
        jugadorRepository.delete(jugador);
    }
}
