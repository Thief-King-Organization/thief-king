package com.example.thief_king.mapper;

import org.springframework.stereotype.Component;

import com.example.thief_king.model.dto.ProfileResponseDTO;
import com.example.thief_king.model.entity.rol.Player;

@Component
public class PlayerMapper {
    
    public ProfileResponseDTO toProfileResponse(Player player) {
        if (player == null) return null;
        return new ProfileResponseDTO(
            player.getId(),
            player.getName(),
            player.getSurname(),
            player.getEmail(),
            player.getAlias()
        );
    }
}