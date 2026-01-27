package com.example.thief_king.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.thief_king.model.entity.Jugador;

import java.util.Optional;

public interface JugadorRepository extends JpaRepository<Jugador, Integer> {
    boolean existsByEmail(String email);
    boolean existsByAlias(String alias);
    Optional<Jugador> findByAlias(String alias);

    Optional<Jugador> findByEmail(String email);
    
}
