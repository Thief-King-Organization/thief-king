package com.example.thief_king.model.entity.rol;

import java.util.ArrayList;
import java.util.List;

import com.example.thief_king.model.entity.lobby.Participation;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Entity
@Getter 
@Setter
@NoArgsConstructor
@DiscriminatorValue("JUGADOR")
public class Player extends User {
    
    @Column(nullable=false, unique=true)
    @NotBlank
    @Size(min = 3, max = 40)
    private String alias;

    @OneToMany(mappedBy = "player")
    private List<Participation> participations = new ArrayList<>();

    public Player(
      Integer id,
      String name,
      String surname,
      String email,
      String password,
      String alias
    ) {
        super(id, name, surname, email, password);
        this.alias = alias;
    }
}