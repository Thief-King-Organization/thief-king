package com.example.thief_king.service;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import com.example.thief_king.model.dto.PublicGameDTO;

@Service
public class GameEventPublisher {

    private final SimpMessagingTemplate messaging;

    public GameEventPublisher(SimpMessagingTemplate messaging) {
        this.messaging = messaging;
    }

    public void created(PublicGameDTO game) {
        messaging.convertAndSend("/topic/public-games/created", game);
    }

}
