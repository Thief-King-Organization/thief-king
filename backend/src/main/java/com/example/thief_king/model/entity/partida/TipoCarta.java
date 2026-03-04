package com.example.thief_king.model.entity.partida;

import com.example.thief_king.model.enums.CategoriaCarta;
import com.example.thief_king.model.enums.Palo;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "tipos_cartas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TipoCarta {
  @Id
  private String id;

  @Enumerated(EnumType.STRING)
  private CategoriaCarta categoria;

  @Enumerated(EnumType.STRING)
  private Palo palo;

  private Integer numero;
  private String descripcion;
}
