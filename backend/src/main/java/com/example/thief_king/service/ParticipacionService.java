package com.example.thief_king.service;

import org.springframework.stereotype.Service;

import com.example.thief_king.model.entity.lobby.Participacion;
import com.example.thief_king.model.entity.lobby.ParticipacionId;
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
    public void save(Participacion participacion){
      participacionRepository.save(participacion);
    }

    @Transactional
    public long countByPartidaId(Long partidaId){
      return participacionRepository.countByPartidaId(partidaId);
    }

    @Transactional(readOnly = true)
    public Participacion findFirstByPartidaId(Long partidaId){
      return participacionRepository.findFirstByPartidaId(partidaId);
    }

    @Transactional(readOnly = true)
    public List<Participacion> findAllByPartidaId(Long partidaId){
      return participacionRepository.findAllByPartidaId(partidaId);
    }

    @Transactional
    public void deleteById(ParticipacionId id){
      participacionRepository.deleteById(id);
    }

    @Transactional
    public Boolean existsById(ParticipacionId id){
      return participacionRepository.existsById(id);
    }

    @Transactional
    public void flush(){
      participacionRepository.flush();
    }
}


