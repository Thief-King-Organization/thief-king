package com.example.thief_king.model.entity.rol;

import java.util.ArrayList;
import java.util.List;

import com.example.thief_king.model.entity.lobby.Participacion;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

@Entity
@Getter 
@Setter
@NoArgsConstructor
@DiscriminatorValue("JUGADOR")
public class Jugador extends Usuario {
    
    @Column(nullable=false, unique=true)
    @NotBlank
    @Size(min = 3, max = 40)
    private String alias;

    @OneToMany(mappedBy = "jugador")
    private List<Participacion> participaciones = new ArrayList<>();

    public Jugador(Integer id, String nombre, String apellidos, String email, String password, String alias) {
        super(id, nombre, apellidos, email, password);
        this.alias = alias;
    }
}