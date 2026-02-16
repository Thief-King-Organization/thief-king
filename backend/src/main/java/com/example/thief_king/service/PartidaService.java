package com.example.thief_king.service;

import com.example.thief_king.model.dto.CrearPartidaDTO;
import com.example.thief_king.model.dto.PublicGameDTO;
import com.example.thief_king.model.entity.*;
import com.example.thief_king.model.enums.EstadoPartida;
import com.example.thief_king.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PartidaService {

    private final PartidaRepository partidaRepository;
    private final JugadorRepository jugadorRepository;
    private final ParticipacionRepository participacionRepository;
    private final GameEventPublisher gameEventPublisher;

    public PartidaService(PartidaRepository partidaRepository, JugadorRepository jugadorRepository, 
      ParticipacionRepository participacionRepository, GameEventPublisher gameEventPublisher) {
        this.partidaRepository = partidaRepository;
        this.jugadorRepository = jugadorRepository;
        this.participacionRepository = participacionRepository;
        this.gameEventPublisher = gameEventPublisher;
    }

    @Transactional
    public Long crearPartida(String email, CrearPartidaDTO dto) {
        if (partidaRepository.isJugadorInActiveGame(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya estás en una partida activa");
        }

        Jugador anfitrion = jugadorRepository.findByEmail(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        Partida partida = Partida.builder()
                .maxJugadores(dto.maxJugadores())
                .esPrivada(dto.esPrivada())
                .estado(EstadoPartida.LOBBY)
                .fechaCreacion(LocalDateTime.now())
                .codigo(Boolean.TRUE.equals(dto.esPrivada()) ? generarCodigo() : null)
                .anfitrion(anfitrion)
                .build();

        partida = partidaRepository.save(partida);

        Participacion participacion = Participacion.builder()
                .id(new ParticipacionId(anfitrion.getId(), partida.getId()))
                .jugador(anfitrion)
                .partida(partida)
                .esAnfitrion(true)
                .build();

        participacionRepository.save(participacion);
        
        if (!Boolean.TRUE.equals(dto.esPrivada())) {
            gameEventPublisher.created(new PublicGameDTO(
                partida.getId(),
                partida.getMaxJugadores(),
                1
            ));
        }
        return partida.getId();
    }

    private String generarCodigo() {
        return UUID.randomUUID().toString().substring(0, 10).toUpperCase();
    }

    @Transactional(readOnly = true)
    public List<PublicGameDTO> findAllPublicGames() {
        List<Partida> publicGames = partidaRepository.findAllPublicGames();
        List<PublicGameDTO> publicGamesDTO = publicGames.stream().map(
          p -> new PublicGameDTO(
            p.getId(),
            p.getMaxJugadores(),
            p.getParticipaciones().size()
          )
        ).collect(Collectors.toList());
        return publicGamesDTO;
    }
}