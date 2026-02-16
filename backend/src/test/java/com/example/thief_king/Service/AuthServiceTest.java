package com.example.thief_king.service;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import com.example.thief_king.model.dto.*;
import com.example.thief_king.model.entity.Jugador;
import com.example.thief_king.service.AuthService;
import com.example.thief_king.service.JugadorService;
import com.example.thief_king.service.JwtService;
import com.example.thief_king.mapper.JugadorMapper;
import org.junit.jupiter.api.Test;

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

    @Mock
    private JugadorMapper jugadorMapper;

    @InjectMocks
    AuthService authService;
    
    @Test
    void registerUserCorrectly() {
        // GIVEN
        String rawPassword = "Password123.";
        RegisterRequestDTO request = new RegisterRequestDTO(
                "Juan", "Pérez", "juan@correo.com", rawPassword, "juanito"
        );

        when(jugadorService.existsByEmail(anyString())).thenReturn(false);
        when(jugadorService.existsByAlias(anyString())).thenReturn(false);
        when(encoder.encode(rawPassword)).thenReturn("HASH");
        
        Jugador saved = new Jugador(1, "Juan", "Pérez", "juan@correo.com", "HASH", "juanito");
        when(jugadorService.getJugadorByEmail("juan@correo.com")).thenReturn(Optional.of(saved));

        ProfileResponse expectedResponse = new ProfileResponse(1, "Juan", "Pérez", "juan@correo.com", "juanito");
        when(jugadorMapper.toProfileResponse(any(Jugador.class))).thenReturn(expectedResponse);

        // WHEN
        ProfileResponse res = authService.register(request);

        // THEN
        assertNotNull(res);
        assertEquals(1, res.id());
        
        ArgumentCaptor<Jugador> captor = ArgumentCaptor.forClass(Jugador.class);
        verify(jugadorService).save(captor.capture());
        
        Jugador triedSaved = captor.getValue();
        assertEquals("HASH", triedSaved.getPassword());
        assertEquals("juan@correo.com", triedSaved.getEmail());
    }

    @Test
    void registerSanitizesInputs() {
        // GIVEN
        RegisterRequestDTO dirtyRequest = new RegisterRequestDTO(
            " Juan ", " Perez ", "JUAN@Correo.Com ", "Pass123.", "  juanito  "
        );

        when(jugadorService.existsByEmail("juan@correo.com")).thenReturn(false);
        when(jugadorService.existsByAlias("juanito")).thenReturn(false);
        when(encoder.encode(anyString())).thenReturn("HASH");
        when(jugadorService.getJugadorByEmail(anyString())).thenReturn(Optional.of(new Jugador()));

        when(jugadorMapper.toProfileResponse(any())).thenReturn(new ProfileResponse(1, "J", "P", "e", "a"));

        // WHEN
        authService.register(dirtyRequest);

        // THEN
        ArgumentCaptor<Jugador> captor = ArgumentCaptor.forClass(Jugador.class);
        verify(jugadorService).save(captor.capture());
        
        assertEquals("juan@correo.com", captor.getValue().getEmail());
        assertEquals("juanito", captor.getValue().getAlias());
        assertEquals("Juan", captor.getValue().getNombre());
    }

    @Test
    void registerFailsIfExistentEmail() {
        // GIVEN
        when(jugadorService.existsByEmail("a@a.com")).thenReturn(true);

        RegisterRequestDTO request = new RegisterRequestDTO(
                "A", "B", " a@a.com ", "Password123.", "alias"
        );

        // WHEN
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> authService.register(request));

        // THEN
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals("El email ya está en uso.", ex.getReason()); 
        verify(jugadorService, never()).save(any());
        verify(encoder, never()).encode(anyString());
    }

    @Test
    void registerFailsIfExistentAlias() {
        // GIVEN
        when(jugadorService.existsByEmail(anyString())).thenReturn(false);
        when(jugadorService.existsByAlias("alias_ocupado")).thenReturn(true);

        RegisterRequestDTO request = new RegisterRequestDTO(
                "A", "B", "nuevo@correo.com", "Pass123.", "alias_ocupado"
        );

        //WHEN
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> authService.register(request));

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
        when(jugadorMapper.toProfileResponse(jugador)).thenReturn(new ProfileResponse(1, "Anto", "Gonzalez", email, alias));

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
        when(jugadorMapper.toProfileResponse(jugador)).thenReturn(new ProfileResponse(2, "Lupin", "III", email, alias));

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

        LoginRequestDTO request = new LoginRequestDTO(email, rawPassword);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> authService.login(request));

        assertEquals(401, ex.getStatusCode().value());
        assertEquals("Credenciales inválidas.", ex.getReason());
    }

    @Test
    void loginFailsWithNonExistentUser() {
        String email = "fantasma@correo.com";
        when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.empty());

        LoginRequestDTO request = new LoginRequestDTO(email, "password");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> authService.login(request));

        assertEquals(401, ex.getStatusCode().value());
        assertEquals("Credenciales inválidas.", ex.getReason());
    }

}
