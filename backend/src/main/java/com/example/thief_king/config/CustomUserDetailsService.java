package com.example.thief_king.config;

import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.repository.PlayerRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {
  private final PlayerRepository jugadorRepository;

  public CustomUserDetailsService(PlayerRepository jugadorRepository) {
    this.jugadorRepository = jugadorRepository;
  }

  @Override
  public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
    Player jugador = jugadorRepository.findByEmail(username)
                    .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));

            return org.springframework.security.core.userdetails.User
                    .withUsername(jugador.getEmail())
                    .password(jugador.getPassword())
                    .roles("JUGADOR")
                    .build();
  }
}