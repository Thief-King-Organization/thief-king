package com.example.thief_king.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record JoinByCodeRequestDTO(        
  @NotBlank(message = "El código no puede estar vacío.")
  @Size(min = 10, max = 10, message = "El código debe tener exactamente 10 caracteres.")
  String codigo){
}