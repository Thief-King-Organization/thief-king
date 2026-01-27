package com.example.thief_king.Service;

import org.junit.jupiter.api.*;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.thief_king.model.dto.ProfileResponse;
import com.example.thief_king.model.dto.RegisterRequestDTO;
import com.example.thief_king.model.entity.Jugador;
import com.example.thief_king.repository.JugadorRepository;
import com.example.thief_king.service.AuthService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

public class AuthServiceTest {

    @Test
    void registerUserCorrectly() {
        JugadorRepository repo = mock(JugadorRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);

        when(repo.existsByEmail(anyString())).thenReturn(false);
        when(repo.existsByAlias(anyString())).thenReturn(false);
        when(encoder.encode("Password123")).thenReturn("HASH");
        when(repo.save(any(Jugador.class))).thenAnswer(inv -> {
            Jugador j = inv.getArgument(0);
            j.setId(1);
            return j;
        });

        AuthService service = new AuthService(repo, encoder);

        ProfileResponse res = service.register(new RegisterRequestDTO(
                "Juan", "Pérez", "juan@correo.com", "Password123", "juanito"
        ));

        assertEquals(1, res.id());
        verify(encoder).encode("Password123");
        verify(repo).save(any(Jugador.class));
    }

    @Test
    void registerFailsIfExistentEmail() {
        JugadorRepository repo = mock(JugadorRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);

        when(repo.existsByEmail("a@a.com")).thenReturn(true);

        AuthService service = new AuthService(repo, encoder);

        var ex = assertThrows(IllegalArgumentException.class,
                () -> service.register(new RegisterRequestDTO("A","B","a@a.com","Password123","alias")));
        assertEquals("EMAIL_EN_USO", ex.getMessage());
    }

    @Test
    void registerFailsIfExistentUsername() {
        JugadorRepository repo = mock(JugadorRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);

        when(repo.existsByAlias("alias")).thenReturn(true);

        AuthService service = new AuthService(repo, encoder);

        var ex = assertThrows(IllegalArgumentException.class,
                () -> service.register(new RegisterRequestDTO("A","B","a@a.com","Password123","alias")));
        assertEquals("ALIAS_EN_USO", ex.getMessage());
    }
}
