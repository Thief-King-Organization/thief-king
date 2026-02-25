package com.example.thief_king.config;

import com.example.thief_king.model.entity.rol.Jugador;
import com.example.thief_king.repository.JugadorRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {
  private final JugadorRepository jugadorRepository;

  public CustomUserDetailsService(JugadorRepository jugadorRepository) {
    this.jugadorRepository = jugadorRepository;
  }

  @Override
  public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
    Jugador jugador = jugadorRepository.findByEmail(username)
                    .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));

            return org.springframework.security.core.userdetails.User
                    .withUsername(jugador.getEmail())
                    .password(jugador.getPassword())
                    .roles("JUGADOR")
                    .build();
  }
}