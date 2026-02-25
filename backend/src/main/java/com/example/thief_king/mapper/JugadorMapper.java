package com.example.thief_king.mapper;

import org.springframework.stereotype.Component;

import com.example.thief_king.model.dto.ProfileResponseDTO;
import com.example.thief_king.model.entity.rol.Jugador;

@Component
public class JugadorMapper {
    
    public ProfileResponseDTO toProfileResponse(Jugador jugador) {
        if (jugador == null) return null;
        return new ProfileResponseDTO(
            jugador.getId(),
            jugador.getNombre(),
            jugador.getApellidos(),
            jugador.getEmail(),
            jugador.getAlias()
        );
    }
}