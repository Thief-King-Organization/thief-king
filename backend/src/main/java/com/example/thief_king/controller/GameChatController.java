package com.example.thief_king.controller;

import java.time.LocalDateTime;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;

import com.example.thief_king.model.dto.game.chat.ChatMessageDTO;
import com.example.thief_king.model.dto.game.chat.ChatMessageRequestDTO;

import lombok.RequiredArgsConstructor;

@Controller
@RequiredArgsConstructor
public class GameChatController {

    private final SimpMessagingTemplate messagingTemplate;

    @MessageMapping("/game/{gameId}/chat")
    public void sendChatMessage(
            @DestinationVariable Long gameId,
            ChatMessageRequestDTO message
    ) {
      ChatMessageDTO outgoingMessage = new ChatMessageDTO(
                gameId,
                message.alias(),
                message.message(),
                LocalDateTime.now()
        );
      messagingTemplate.convertAndSend("/topic/game/" + gameId + "/chat", outgoingMessage);
    }
}
