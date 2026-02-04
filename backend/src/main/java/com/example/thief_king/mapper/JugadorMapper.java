package com.example.thief_king.mapper;

import org.springframework.stereotype.Component;

import com.example.thief_king.model.dto.ProfileResponse;
import com.example.thief_king.model.entity.Jugador;

@Component
public class JugadorMapper {
    
    public ProfileResponse toProfileResponse(Jugador jugador) {
        if (jugador == null) return null;
        return new ProfileResponse(
            jugador.getId(),
            jugador.getNombre(),
            jugador.getApellidos(),
            jugador.getEmail(),
            jugador.getAlias()
        );
    }
}