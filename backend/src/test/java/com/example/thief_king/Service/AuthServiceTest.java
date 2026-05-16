package com.example.thief_king.service;

import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import com.example.thief_king.model.dto.*;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.mapper.PlayerMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

  @Mock
  private PlayerService playerService;

  @Mock
  private PasswordEncoder encoder;

  @Mock
  private JwtService jwtService;

  @Mock
  private PlayerMapper playerMapper;

  @InjectMocks
  AuthService authService;

  @Test
  void registerUserCorrectly() {
    // GIVEN
    String rawPassword = "Password123.";
    RegisterRequestDTO request = new RegisterRequestDTO(
        "Juan", "Pérez", "juan@correo.com", rawPassword, "juanito");

    when(playerService.existsByEmail(anyString())).thenReturn(false);
    when(playerService.existsByAlias(anyString())).thenReturn(false);
    when(encoder.encode(rawPassword)).thenReturn("HASH");

    Player saved = new Player(1, "Juan", "Pérez", "juan@correo.com", "HASH", "juanito");
    when(playerService.getPlayerByEmail("juan@correo.com")).thenReturn(Optional.of(saved));

    ProfileResponseDTO expectedResponse = new ProfileResponseDTO(1, "Juan", "Pérez", "juan@correo.com", "juanito");
    when(playerMapper.toProfileResponse(any(Player.class))).thenReturn(expectedResponse);

    // WHEN
    ProfileResponseDTO res = authService.register(request);

    // THEN
    assertNotNull(res);
    assertEquals(1, res.id());

    ArgumentCaptor<Player> captor = ArgumentCaptor.forClass(Player.class);
    verify(playerService).save(captor.capture());

    Player triedSaved = captor.getValue();
    assertEquals("HASH", triedSaved.getPassword());
    assertEquals("juan@correo.com", triedSaved.getEmail());
  }

  @Test
  void registerSanitizesInputs() {
    // GIVEN
    RegisterRequestDTO dirtyRequest = new RegisterRequestDTO(
        " Juan ", " Perez ", "JUAN@Correo.Com ", "Pass123.", "  juanito  ");

    when(playerService.existsByEmail("juan@correo.com")).thenReturn(false);
    when(playerService.existsByAlias("juanito")).thenReturn(false);
    when(encoder.encode(anyString())).thenReturn("HASH");
    when(playerService.getPlayerByEmail(anyString())).thenReturn(Optional.of(new Player()));

    when(playerMapper.toProfileResponse(any())).thenReturn(new ProfileResponseDTO(1, "J", "P", "e", "a"));

    // WHEN
    authService.register(dirtyRequest);

    // THEN
    ArgumentCaptor<Player> captor = ArgumentCaptor.forClass(Player.class);
    verify(playerService).save(captor.capture());

    assertEquals("juan@correo.com", captor.getValue().getEmail());
    assertEquals("juanito", captor.getValue().getAlias());
    assertEquals("Juan", captor.getValue().getName());
  }

  @Test
  void registerFailsIfExistentEmail() {
    // GIVEN
    when(playerService.existsByEmail("a@a.com")).thenReturn(true);

    RegisterRequestDTO request = new RegisterRequestDTO(
        "A", "B", " a@a.com ", "Password123.", "alias");

    // WHEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> authService.register(request));

    // THEN
    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("El email ya está en uso.", ex.getReason());
    verify(playerService, never()).save(any());
    verify(encoder, never()).encode(anyString());
  }

  @Test
  void registerFailsIfExistentAlias() {
    // GIVEN
    when(playerService.existsByEmail(anyString())).thenReturn(false);
    when(playerService.existsByAlias("alias_ocupado")).thenReturn(true);

    RegisterRequestDTO request = new RegisterRequestDTO(
        "A", "B", "nuevo@correo.com", "Pass123.", "alias_ocupado");

    // WHEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> authService.register(request));

    // THEN
    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("El alias ya está en uso.", ex.getReason());
    verify(playerService, never()).save(any());
    verify(encoder, never()).encode(anyString());
  }

  @Test
  void loginCorrectlyWithMail() {

    String email = "ant@gmail.com";
    String rawPassword = "Secret";
    String hashedPassword = "HASHED_SECRET";
    String alias = "anto";
    String token = "TOKEN_SECRETO";

    Player jugador = new Player(1, "Anto", "Gonzalez", email, hashedPassword, alias);

    when(playerService.getPlayerByEmail(email)).thenReturn(Optional.of(jugador));
    when(encoder.matches(rawPassword, hashedPassword)).thenReturn(true);
    when(jwtService.generateTokenFromEmail(email)).thenReturn(token);
    when(playerMapper.toProfileResponse(jugador)).thenReturn(new ProfileResponseDTO(1, "Anto", "Gonzalez", email, alias));

    AuthResponseDTO response = authService.login(new LoginRequestDTO(email, rawPassword));

    assertNotNull(response);
    assertEquals(token, response.token());
    assertEquals(email, response.user().email());

    verify(playerService).getPlayerByEmail(email);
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

    Player jugador = new Player(2, "Lupin", "III", email, hashedPassword, alias);

    when(playerService.getPlayerByAlias(alias)).thenReturn(Optional.of(jugador));
    when(encoder.matches(rawPassword, hashedPassword)).thenReturn(true);
    when(jwtService.generateTokenFromEmail(email)).thenReturn(token);
    when(playerMapper.toProfileResponse(jugador)).thenReturn(new ProfileResponseDTO(2, "Lupin", "III", email, alias));

    AuthResponseDTO response = authService.login(new LoginRequestDTO(alias, rawPassword));

    assertNotNull(response);
    assertEquals(token, response.token());
    assertEquals(alias, response.user().alias());

    verify(playerService).getPlayerByAlias(alias);
    verify(playerService, never()).getPlayerByEmail(anyString());
    verify(encoder).matches(rawPassword, hashedPassword);
    verify(jwtService).generateTokenFromEmail(email);
  }

  @Test
  void loginFailsWithWrongPassword() {

    String email = "juan@correo.com";
    String rawPassword = "WrongPassword";
    String hashedPassword = "REAL_HASHED_PASSWORD";
    String alias = "juanito";

    Player jugador = new Player(1, "Juan", "Pérez", email, hashedPassword, alias);

    when(playerService.getPlayerByEmail(email)).thenReturn(Optional.of(jugador));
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
    when(playerService.getPlayerByEmail(email)).thenReturn(Optional.empty());

    LoginRequestDTO request = new LoginRequestDTO(email, "password");

    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> authService.login(request));

    assertEquals(401, ex.getStatusCode().value());
    assertEquals("Credenciales inválidas.", ex.getReason());
  }

}
