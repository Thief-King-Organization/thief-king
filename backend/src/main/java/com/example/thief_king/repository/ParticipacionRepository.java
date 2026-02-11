package com.example.thief_king.repository;

import com.example.thief_king.model.entity.Participacion;
import com.example.thief_king.model.entity.ParticipacionId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParticipacionRepository extends JpaRepository<Participacion, ParticipacionId> {
}