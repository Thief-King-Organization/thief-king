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

    @OneToMany(mappedBy = "jugador")
    private List<Participation> participaciones = new ArrayList<>();

    public Player(Integer id, String nombre, String apellidos, String email, String password, String alias) {
        super(id, nombre, apellidos, email, password);
        this.alias = alias;
    }
}