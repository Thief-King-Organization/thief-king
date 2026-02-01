package com.example.thief_king.Service;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import com.example.thief_king.model.dto.ProfileResponse;
import com.example.thief_king.model.dto.RegisterRequestDTO;
import com.example.thief_king.model.dto.AuthResponse;
import com.example.thief_king.model.dto.LoginRequestDTO;
import com.example.thief_king.model.entity.Jugador;
import com.example.thief_king.repository.JugadorRepository;
import com.example.thief_king.service.AuthService;
import com.example.thief_king.service.JugadorService;
import com.example.thief_king.service.JwtService;

import io.jsonwebtoken.Jwt;
import jakarta.inject.Inject;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private JugadorService jugadorService;
    
    @Mock
    private PasswordEncoder encoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    AuthService authService;
    
    @Test
    void registerUserCorrectly() {
        // GIVEN
        when(jugadorService.existsByEmail(anyString())).thenReturn(false);
        when(jugadorService.existsByAlias(anyString())).thenReturn(false);
        when(encoder.encode("Password123.")).thenReturn("HASH");
        Jugador saved = new Jugador(
                1, "Juan", "Pérez", "juan@correo.com", "HASH", "juanito"
        );
        doNothing().when(jugadorService).save(any(Jugador.class));
        when(jugadorService.getJugadorByEmail("juan@correo.com")).thenReturn(Optional.of(saved));

        // WHEN
        ProfileResponse res = authService.register(new RegisterRequestDTO(
                "Juan", "Pérez", "juan@correo.com", "Password123.", "juanito"
        ));

        // THEN
        assertEquals(1, res.id());
        assertEquals("Juan", res.nombre());
        assertEquals("Pérez", res.apellidos());
        assertEquals("juan@correo.com", res.email());
        assertEquals("juanito", res.alias());
        verify(encoder).encode("Password123.");
        verify(jugadorService).save(any(Jugador.class));
        verify(jugadorService).getJugadorByEmail("juan@correo.com");
    }

    @Test
    void registerFailsIfExistentEmail() {
        // GIVEN
        when(jugadorService.existsByEmail("a@a.com")).thenReturn(true);

        // WHEN
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> authService.register(new RegisterRequestDTO(
                        "A", "B", "a@a.com", "Password123.", "alias"
                )));
        
        // THEN
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals("El email ya está en uso.", ex.getReason());
        verify(jugadorService, never()).save(any());
        verify(encoder, never()).encode(anyString());
    }

    @Test
    void registerFailsIfExistentAlias() {
        // GIVEN
        when(jugadorService.existsByEmail("a@a.com")).thenReturn(false);
        when(jugadorService.existsByAlias("alias")).thenReturn(true);
        
        //WHEN
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> authService.register(new RegisterRequestDTO(
                        "A", "B", "a@a.com", "Password123.", "alias"
                )));
        
        //THEN
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals("El alias ya está en uso.", ex.getReason());
        verify(jugadorService, never()).save(any());
        verify(encoder, never()).encode(anyString());
    }

    @Test
    void loginCorrectlyWithMail() {

        String email = "ant@gmail.com";
        String rawPassword = "Secret";
        String hashedPassword = "HASHED_SECRET";
        String alias = "anto";
        String token = "TOKEN_SECRETO";

        Jugador jugador = new Jugador(1, "Anto", "Gonzalez", email, hashedPassword, alias);

        when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.of(jugador));
        when(encoder.matches(rawPassword, hashedPassword)).thenReturn(true);
        when(jwtService.generateTokenFromEmail(email)).thenReturn(token);

        AuthResponse response = authService.login(new LoginRequestDTO(email, rawPassword));
        
        assertNotNull(response);
        assertEquals(token, response.token());
        assertEquals(email, response.user().email());

        verify(jugadorService).getJugadorByEmail(email);
        verify(encoder).matches(rawPassword, hashedPassword);
        verify(jwtService).generateTokenFromEmail(email);
    }
    
    @Test
    void loginCorrectlyWithAlias() {

        String email = "ladron@correo.com";
        String rawPassword = "SecretPassword";
        String hashedPassword = "HASHED_SECRET";
        String alias = "el_ladron";
        String token = "TOKEN_SUPER_SECRETO";

        Jugador jugador = new Jugador(2, "Lupin", "III", email, hashedPassword, alias);

        when(jugadorService.getJugadorByAlias(alias)).thenReturn(Optional.of(jugador));
        when(encoder.matches(rawPassword, hashedPassword)).thenReturn(true);
        when(jwtService.generateTokenFromEmail(email)).thenReturn(token);

        AuthResponse response = authService.login(new LoginRequestDTO(alias, rawPassword));

        assertNotNull(response);
        assertEquals(token, response.token());
        assertEquals(alias, response.user().alias());

        verify(jugadorService).getJugadorByAlias(alias);
        verify(jugadorService, never()).getJugadorByEmail(anyString());
        verify(encoder).matches(rawPassword, hashedPassword);
        verify(jwtService).generateTokenFromEmail(email);
    }

    @Test
    void loginFailsWithWrongPassword() {

        String email = "juan@correo.com";
        String rawPassword = "WrongPassword";
        String hashedPassword = "REAL_HASHED_PASSWORD";
        String alias = "juanito";

        Jugador jugador = new Jugador(1, "Juan", "Pérez", email, hashedPassword, alias);

        when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.of(jugador));
        when(encoder.matches(rawPassword, hashedPassword)).thenReturn(false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> authService.login(new LoginRequestDTO(email, rawPassword)));

        assertEquals(401, ex.getStatusCode().value());
        assertEquals("Credenciales inválidas.", ex.getReason());
    }

    @Test
    void loginFailsWithNonExistentUser() {

        String email = "fantasma@correo.com";
        when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> authService.login(new LoginRequestDTO(email, "password")));

        assertEquals(401, ex.getStatusCode().value());
        assertEquals("Credenciales inválidas.", ex.getReason());
    }

}
