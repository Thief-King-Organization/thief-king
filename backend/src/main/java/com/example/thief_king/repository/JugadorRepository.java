package com.example.thief_king.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.example.thief_king.model.entity.rol.Jugador;

import java.util.Optional;

public interface JugadorRepository extends JpaRepository<Jugador, Integer> {
    boolean existsByEmail(String email);
    boolean existsByAlias(String alias);
    Optional<Jugador> findByAlias(String alias);

    Optional<Jugador> findByEmail(String email);
    
    @Query("SELECT j FROM Jugador j WHERE j.email = :identificador OR j.alias = :identificador")
    Optional<Jugador> findByIdentificador(String identificador);

    boolean existsByEmailAndIdNot(String email, Integer id);
    boolean existsByAliasAndIdNot(String alias, Integer id);
}
