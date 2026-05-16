package com.example.thief_king.service;

import org.springframework.stereotype.Service;

import com.example.thief_king.model.entity.lobby.Participation;
import com.example.thief_king.model.entity.lobby.ParticipationId;
import com.example.thief_king.repository.ParticipationRepository;

import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ParticipationService {
    private final ParticipationRepository participationRepository;

    public ParticipationService(ParticipationRepository participationRepository) {
        this.participationRepository = participationRepository;
    }

    @Transactional
    public void save(Participation participation){
      participationRepository.save(participation);
    }

    @Transactional
    public long countByPartidaId(Long gameId){
      return participationRepository.countByGameId(gameId);
    }

    @Transactional(readOnly = true)
    public Participation findFirstByPartidaId(Long gameId){
      return participationRepository.findFirstByGameId(gameId);
    }

    @Transactional(readOnly = true)
    public List<Participation> findAllByPartidaId(Long gameId){
      return participationRepository.findAllByGameId(gameId);
    }

    @Transactional
    public void deleteById(ParticipationId id){
      participationRepository.deleteById(id);
    }

    @Transactional
    public Boolean existsById(ParticipationId id){
      return participationRepository.existsById(id);
    }

    @Transactional
    public void flush(){
      participationRepository.flush();
    }
}


