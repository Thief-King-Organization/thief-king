package com.example.thief_king.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.example.thief_king.model.entity.Jugador;
import com.example.thief_king.repository.JugadorRepository;

import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;

@Service
public class CustomUserDetailsService implements UserDetailsService {
    private final JugadorRepository jugadorRepository;

    public CustomUserDetailsService(JugadorRepository jugadorRepository) {
        this.jugadorRepository = jugadorRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String identificador) throws UsernameNotFoundException {

        Jugador jugador = jugadorRepository.findByIdentificador(identificador)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas."));

        return new User(
                jugador.getEmail(),
                jugador.getPassword(),
                Collections.emptyList());
    }
}
