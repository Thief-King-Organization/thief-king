package com.example.thief_king.repository;

import com.example.thief_king.model.entity.partida.CardType;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TipoCartaRepository extends JpaRepository<CardType, String> {
}
