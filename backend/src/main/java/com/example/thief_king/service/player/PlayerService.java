package com.example.thief_king.service.player;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.example.thief_king.mapper.JugadorMapper;
import com.example.thief_king.model.dto.ChangePasswordRequestDTO;
import com.example.thief_king.model.dto.ProfileResponseDTO;
import com.example.thief_king.model.dto.UpdateProfileRequestDTO;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.repository.PlayerRepository;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.springframework.http.HttpStatus.CONFLICT;

import java.util.Optional;

@Service
public class PlayerService {
    private final PlayerRepository playerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JugadorMapper jugadorMapper;

    public PlayerService(PlayerRepository jugadorRepository, PasswordEncoder passwordEncoder, JugadorMapper jugadorMapper) {
        this.playerRepository = jugadorRepository;
        this.passwordEncoder = passwordEncoder;
        this.jugadorMapper = jugadorMapper;
    }

    @Transactional(readOnly = true)
    public Optional<Player> getJugadorById(Integer id) {
        try {
            return playerRepository.findById(id);
        } catch (Exception e) {
            throw new ResponseStatusException(CONFLICT, "Error retrieving user by id", e);
        }
    }

    public Player getByEmail(String email){
        return playerRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Ladrón no encontrado"
                ));
    }

    @Transactional
    public void save(Player jugador) {
        try {
            playerRepository.save(jugador);
        } catch (Exception e) {
            throw new ResponseStatusException(CONFLICT, "Error saving user", e);
        }
    }

    @Transactional(readOnly = true)
    public Optional<Player> getJugadorByEmail(String email) {
        try {
            return playerRepository.findByEmail(email);
        } catch (Exception e) {
            throw new ResponseStatusException(CONFLICT, "Error retrieving user by email", e);
        }
    }

    @Transactional(readOnly = true)
    public Optional<Player> getJugadorByAlias(String alias) {
        try {
            return playerRepository.findByAlias(alias);
        } catch (Exception e) {
            throw new ResponseStatusException(CONFLICT, "Error retrieving user by alias", e);
        }
    }

    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {
        try {
            return playerRepository.existsByEmail(email);
        } catch (Exception e) {
            throw new ResponseStatusException(CONFLICT, "Error checking existence by email", e);
        }
    }

    @Transactional(readOnly = true)
    public boolean existsByAlias(String alias) {
        try {
            return playerRepository.existsByAlias(alias);
        } catch (Exception e) {
            throw new ResponseStatusException(CONFLICT, "Error checking existence by alias", e);
        }
    }

    @Transactional(readOnly = true)
    public ProfileResponseDTO getProfileByEmail(String email) {
        Player jugador = playerRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Ladrón no encontrado"
                ));

        return jugadorMapper.toProfileResponse(jugador);
    }

    @Transactional(readOnly = true)
    public boolean existsByEmailAndIdNot(String email, Integer id) {
        try {
            return playerRepository.existsByEmailAndIdNot(email, id);
        } catch (Exception e) {
            throw new ResponseStatusException(CONFLICT, "Error checking existence by email and id", e);
        }
    }

    @Transactional(readOnly = true)
    public boolean existsByAliasAndIdNot(String alias, Integer id) {
        try {
            return playerRepository.existsByAliasAndIdNot(alias, id);
        } catch (Exception e) {
            throw new ResponseStatusException(CONFLICT, "Error checking existence by alias and id", e);
        }
    }

    @Transactional
    public ProfileResponseDTO updateProfile(String emailActual, UpdateProfileRequestDTO request) {
        Player jugador = playerRepository.findByEmail(emailActual)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        if (request.email() != null && !request.email().equals(jugador.getEmail())) {
            if (playerRepository.existsByEmailAndIdNot(request.email(), jugador.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "El email ya está en uso por otro usuario.");
            }
            jugador.setEmail(request.email());
        }

        if (request.alias() != null && !request.alias().equals(jugador.getAlias())) {
            if (playerRepository.existsByAliasAndIdNot(request.alias(), jugador.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "El alias ya está en uso por otro usuario.");
            }
            jugador.setAlias(request.alias());
        }

        if (request.nombre() != null) jugador.setNombre(request.nombre());
        if (request.apellidos() != null) jugador.setApellidos(request.apellidos());

        playerRepository.save(jugador);
        
        return jugadorMapper.toProfileResponse(jugador);
    }

    @Transactional
    public void changePassword(String email, ChangePasswordRequestDTO request) {
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Las contraseñas no coinciden.");
        }

        Player jugador = playerRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado."));

        if (!passwordEncoder.matches(request.oldPassword(), jugador.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "La contraseña actual es incorrecta.");
        }

        jugador.setPassword(passwordEncoder.encode(request.newPassword()));
        playerRepository.save(jugador);
    }

    @Transactional
    public void deleteByEmail(String email) {
        Player jugador = playerRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
        playerRepository.delete(jugador);
    }

    public Integer findPlayerIndex(GameState estadoJuego, Integer jugadorId) {
      for (int i = 0; i < estadoJuego.getPlayers().size(); i++) {
        if (estadoJuego.getPlayers().get(i).jugadorId().equals(jugadorId)) {
          return i;
        }
      }

      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El jugador no pertenece a esta partida");
    }
}
