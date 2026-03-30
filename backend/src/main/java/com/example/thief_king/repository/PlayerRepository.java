package com.example.thief_king.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.example.thief_king.model.entity.rol.Player;

import java.util.Optional;

public interface PlayerRepository extends JpaRepository<Player, Integer> {
    boolean existsByEmail(String email);
    boolean existsByAlias(String alias);
    Optional<Player> findByAlias(String alias);

    Optional<Player> findByEmail(String email);
    
    @Query("SELECT j FROM Jugador j WHERE j.email = :identificador OR j.alias = :identificador")
    Optional<Player> findByIdentificador(String identificador);

    boolean existsByEmailAndIdNot(String email, Integer id);
    boolean existsByAliasAndIdNot(String alias, Integer id);
}
