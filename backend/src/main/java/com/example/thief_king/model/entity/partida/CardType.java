package com.example.thief_king.model.entity.partida;

import com.example.thief_king.model.enums.CardCategory;
import com.example.thief_king.model.enums.Suit;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "tipos_cartas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CardType {
  @Id
  private String id;

  @Enumerated(EnumType.STRING)
  private CardCategory category;

  @Enumerated(EnumType.STRING)
  private Suit suit;

  private Integer number;
  private String description;
}
