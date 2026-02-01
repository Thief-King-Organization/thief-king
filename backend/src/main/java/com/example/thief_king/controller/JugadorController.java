package com.example.thief_king.controller;

import com.example.thief_king.model.dto.ProfileResponse;
import com.example.thief_king.service.JugadorService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/player")
public class JugadorController {

    private final JugadorService jugadorService;

    public JugadorController(JugadorService jugadorService) {
        this.jugadorService = jugadorService;
    }

    @GetMapping("/profile")
    public ProfileResponse getMyProfile(Authentication authentication) {
        return jugadorService.getProfileByEmail(authentication.getName());
    }
}