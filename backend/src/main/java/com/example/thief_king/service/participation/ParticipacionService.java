package com.example.thief_king.service.participation;

import org.springframework.stereotype.Service;

import com.example.thief_king.model.entity.lobby.Participation;
import com.example.thief_king.model.entity.lobby.ParticipationId;
import com.example.thief_king.repository.ParticipacionRepository;

import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ParticipacionService {
    private final ParticipacionRepository participacionRepository;

    public ParticipacionService(ParticipacionRepository participacionRepository) {
        this.participacionRepository = participacionRepository;
    }

    @Transactional
    public void save(Participation participacion){
      participacionRepository.save(participacion);
    }

    @Transactional
    public long countByPartidaId(Long partidaId){
      return participacionRepository.countByGameId(partidaId);
    }

    @Transactional(readOnly = true)
    public Participation findFirstByPartidaId(Long partidaId){
      return participacionRepository.findFirstByGameId(partidaId);
    }

    @Transactional(readOnly = true)
    public List<Participation> findAllByPartidaId(Long partidaId){
      return participacionRepository.findAllByGameId(partidaId);
    }

    @Transactional
    public void deleteById(ParticipationId id){
      participacionRepository.deleteById(id);
    }

    @Transactional
    public Boolean existsById(ParticipationId id){
      return participacionRepository.existsById(id);
    }

    @Transactional(readOnly = true)
    public boolean existsPlayerInGame(String email, Long gameId) {
      return participacionRepository.existsPlayerInGame(email, gameId);
    }

    @Transactional
    public void flush(){
      participacionRepository.flush();
    }
}


