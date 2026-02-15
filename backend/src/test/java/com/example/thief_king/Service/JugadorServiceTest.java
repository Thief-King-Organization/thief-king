package com.example.thief_king.service;

import com.example.thief_king.mapper.JugadorMapper;
import com.example.thief_king.model.dto.ChangePasswordRequestDTO;
import com.example.thief_king.model.dto.ProfileResponse;
import com.example.thief_king.model.dto.UpdateProfileRequestDTO;
import com.example.thief_king.model.entity.Jugador;
import com.example.thief_king.repository.JugadorRepository;
import com.example.thief_king.service.JugadorService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JugadorServiceTest {

    @Mock
    private JugadorRepository jugadorRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JugadorMapper jugadorMapper;

    @InjectMocks
    private JugadorService jugadorService;

    @Test
    void getJugadorByIdReturnsOptional() {
        // GIVEN
        Jugador jugador = new Jugador(1, "Juan", "Pérez", "juan@correo.com", "HASH", "juanito");
        when(jugadorRepository.findById(1)).thenReturn(Optional.of(jugador));

        // WHEN
        Optional<Jugador> res = jugadorService.getJugadorById(1);

        // THEN
        assertTrue(res.isPresent());
        assertEquals(1, res.get().getId());
        verify(jugadorRepository).findById(1);
    }

    @Test
    void getJugadorByIdWrapsExceptionAsConflict() {
        // GIVEN
        when(jugadorRepository.findById(anyInt())).thenThrow(new RuntimeException("DB down"));

        // WHEN
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> jugadorService.getJugadorById(1));

        // THEN
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals("Error retrieving user by id", ex.getReason());
        verify(jugadorRepository).findById(1);
    }

    @Test
    void saveCallsRepositorySave() {
        // GIVEN
        Jugador jugador = new Jugador(null, "Juan", "Pérez", "juan@correo.com", "HASH", "juanito");

        // WHEN
        jugadorService.save(jugador);

        // THEN
        verify(jugadorRepository).save(jugador);
    }

    @Test
    void saveWrapsExceptionAsConflict() {
        // GIVEN
        Jugador jugador = new Jugador(null, "Juan", "Pérez", "juan@correo.com", "HASH", "juanito");
        when(jugadorRepository.save(any(Jugador.class))).thenThrow(new RuntimeException("Insert failed"));

        // WHEN
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> jugadorService.save(jugador));

        // THEN
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals("Error saving user", ex.getReason());
        verify(jugadorRepository).save(jugador);
    }

    @Test
    void getJugadorByEmailReturnsOptional() {
        // GIVEN
        String email = "juan@correo.com";
        Jugador jugador = new Jugador(1, "Juan", "Pérez", email, "HASH", "juanito");
        when(jugadorRepository.findByEmail(email)).thenReturn(Optional.of(jugador));

        // WHEN
        Optional<Jugador> res = jugadorService.getJugadorByEmail(email);

        // THEN
        assertTrue(res.isPresent());
        assertEquals(email, res.get().getEmail());
        verify(jugadorRepository).findByEmail(email);
    }

    @Test
    void getJugadorByEmailWrapsExceptionAsConflict() {
        // GIVEN
        when(jugadorRepository.findByEmail(anyString())).thenThrow(new RuntimeException("Query failed"));

        // WHEN
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> jugadorService.getJugadorByEmail("a@a.com"));

        // THEN
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals("Error retrieving user by email", ex.getReason());
        verify(jugadorRepository).findByEmail("a@a.com");
    }

    @Test
    void getJugadorByAliasReturnsOptional() {
        // GIVEN
        String alias = "juanito";
        Jugador jugador = new Jugador(1, "Juan", "Pérez", "juan@correo.com", "HASH", alias);
        when(jugadorRepository.findByAlias(alias)).thenReturn(Optional.of(jugador));

        // WHEN
        Optional<Jugador> res = jugadorService.getJugadorByAlias(alias);

        // THEN
        assertTrue(res.isPresent());
        assertEquals(alias, res.get().getAlias());
        verify(jugadorRepository).findByAlias(alias);
    }

    @Test
    void getJugadorByAliasWrapsExceptionAsConflict() {
        // GIVEN
        when(jugadorRepository.findByAlias(anyString())).thenThrow(new RuntimeException("Query failed"));

        // WHEN
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> jugadorService.getJugadorByAlias("alias"));

        // THEN
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals("Error retrieving user by alias", ex.getReason());
        verify(jugadorRepository).findByAlias("alias");
    }

    @Test
    void existsByEmailReturnsBoolean() {
        // GIVEN
        when(jugadorRepository.existsByEmail("a@a.com")).thenReturn(true);

        // WHEN
        boolean exists = jugadorService.existsByEmail("a@a.com");

        // THEN
        assertTrue(exists);
        verify(jugadorRepository).existsByEmail("a@a.com");
    }

    @Test
    void existsByEmailWrapsExceptionAsConflict() {
        // GIVEN
        when(jugadorRepository.existsByEmail(anyString())).thenThrow(new RuntimeException("Exists failed"));

        // WHEN
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> jugadorService.existsByEmail("a@a.com"));

        // THEN
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals("Error checking existence by email", ex.getReason());
        verify(jugadorRepository).existsByEmail("a@a.com");
    }

    @Test
    void existsByAliasReturnsBoolean() {
        // GIVEN
        when(jugadorRepository.existsByAlias("alias")).thenReturn(false);

        // WHEN
        boolean exists = jugadorService.existsByAlias("alias");

        // THEN
        assertFalse(exists);
        verify(jugadorRepository).existsByAlias("alias");
    }

    @Test
    void existsByAliasWrapsExceptionAsConflict() {
        // GIVEN
        when(jugadorRepository.existsByAlias(anyString())).thenThrow(new RuntimeException("Exists failed"));

        // WHEN
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> jugadorService.existsByAlias("alias"));

        // THEN
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals("Error checking existence by alias", ex.getReason());
        verify(jugadorRepository).existsByAlias("alias");
    }

    @Test
    void getProfileByEmailReturnsProfileResponse() {
        // GIVEN
        String email = "juan@correo.com";
        Jugador jugador = new Jugador(1, "Juan", "Pérez", email, "HASH", "juanito");
        when(jugadorRepository.findByEmail(email)).thenReturn(Optional.of(jugador));
        ProfileResponse expectedResponse = new ProfileResponse(1, "Juan", "Pérez", email, "juanito");
        when(jugadorMapper.toProfileResponse(jugador)).thenReturn(expectedResponse);

        // WHEN
        ProfileResponse res = jugadorService.getProfileByEmail(email);

        // THEN
        assertEquals(1, res.id());
        assertEquals("Juan", res.nombre());
        assertEquals("Pérez", res.apellidos());
        assertEquals(email, res.email());
        assertEquals("juanito", res.alias());
        verify(jugadorRepository).findByEmail(email);
    }

    @Test
    void getProfileByEmailThrows404WhenUserNotFound() {
        // GIVEN
        String email = "noexiste@correo.com";
        when(jugadorRepository.findByEmail(email)).thenReturn(Optional.empty());

        // WHEN
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> jugadorService.getProfileByEmail(email));

        // THEN
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertEquals("Ladrón no encontrado", ex.getReason());
        verify(jugadorRepository).findByEmail(email);
    }

    @Test
    void updateProfileSuccess() {
        // GIVEN
        String email = "juan@test.com";
        Jugador jugador = new Jugador(1, "Juan", "P", email, "pass", "juan_alias");
        ProfileResponse expectedResponse = new ProfileResponse(1, "NuevoNombre", "P", email, "NuevoAlias");

        when(jugadorRepository.findByEmail(email)).thenReturn(Optional.of(jugador));
        when(jugadorRepository.existsByAliasAndIdNot("NuevoAlias", 1)).thenReturn(false);
        
        when(jugadorMapper.toProfileResponse(any(Jugador.class))).thenReturn(expectedResponse);

        UpdateProfileRequestDTO request = new UpdateProfileRequestDTO("NuevoNombre", null, null, "NuevoAlias");

        // WHEN
        ProfileResponse actualResponse = jugadorService.updateProfile(email, request);

        // THEN
        assertEquals("NuevoNombre", actualResponse.nombre()); // Verificamos el DTO devuelto
        verify(jugadorRepository).save(jugador); // Verificamos que se guardó
        verify(jugadorMapper).toProfileResponse(jugador); // Verificamos que se usó el mapper
    }

    @Test
    void updateProfileFailsIfEmailTakenByOther() {
        // GIVEN
        Jugador jugador = new Jugador(1, "Juan", "P", "juan@test.com", "pass", "juan");
        when(jugadorRepository.findByEmail("juan@test.com")).thenReturn(Optional.of(jugador));
        
        // Simulamos conflicto: el email nuevo ya existe en otro ID
        when(jugadorRepository.existsByEmailAndIdNot("ocupado@test.com", 1)).thenReturn(true);

        UpdateProfileRequestDTO request = new UpdateProfileRequestDTO(null, null, "ocupado@test.com", null);

        // WHEN & THEN
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, 
            () -> jugadorService.updateProfile("juan@test.com", request));
        
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(jugadorRepository, never()).save(any()); // ¡Importante! Asegurar que no se guardó nada
    }

    @Test
    void changePasswordSuccess() {
        // GIVEN
        String email = "juan@test.com";
        Jugador jugador = new Jugador(1, "Juan", "P", email, "HASH_OLD", "juan");
        
        when(jugadorRepository.findByEmail(email)).thenReturn(Optional.of(jugador));
        when(passwordEncoder.matches("OldPass", "HASH_OLD")).thenReturn(true);
        when(passwordEncoder.encode("NewPass1!")).thenReturn("HASH_NEW");

        ChangePasswordRequestDTO request = new ChangePasswordRequestDTO("OldPass", "NewPass1!", "NewPass1!");

        // WHEN
        jugadorService.changePassword(email, request);

        // THEN
        verify(jugadorRepository).save(jugador);
        verify(passwordEncoder).encode("NewPass1!");
    }

    @Test
    void changePasswordFailsIfConfirmationMismatch() {
        ChangePasswordRequestDTO request = new ChangePasswordRequestDTO("Old", "New", "Diferente");
        
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, 
            () -> jugadorService.changePassword("email", request));
            
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void deleteByEmailDeletesUserWhenExists() {
        // GIVEN
        String email = "juan@correo.com";
        Jugador jugador = new Jugador(1, "Juan", "Pérez", email, "HASH", "juanito");

        when(jugadorRepository.findByEmail(email)).thenReturn(Optional.of(jugador));

        // WHEN
        jugadorService.deleteByEmail(email);

        // THEN
        verify(jugadorRepository).findByEmail(email);
        verify(jugadorRepository).delete(jugador);
    }

    @Test
    void deleteByEmailThrows404WhenUserNotFound() {
        // GIVEN
        String email = "noexiste@correo.com";
        when(jugadorRepository.findByEmail(email)).thenReturn(Optional.empty());

        // WHEN
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> jugadorService.deleteByEmail(email));

        // THEN
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertEquals("Usuario no encontrado", ex.getReason()); // ajusta si tu mensaje es distinto

        verify(jugadorRepository).findByEmail(email);
        verify(jugadorRepository, never()).delete(any(Jugador.class));
    }

}