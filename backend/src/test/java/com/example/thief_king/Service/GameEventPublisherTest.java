package com.example.thief_king.service;

import com.example.thief_king.model.dto.PublicGameDTO;
import com.example.thief_king.service.game.GameEventPublisher;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class GameEventPublisherTest {

  @Mock
  private SimpMessagingTemplate messagingTemplate;

  @InjectMocks
  private GameEventPublisher publisher;

  @Test
  void createdSendsMessageToCorrectTopic() {
    PublicGameDTO dto = new PublicGameDTO(10L, 6, 10, 1, "Anfitrion");
    publisher.created(dto);
    verify(messagingTemplate).convertAndSend("/topic/public-games/created", dto);
  }

  @Test
  void playerJoinedSendsMessageToCorrectTopic() {
    PublicGameDTO dto = new PublicGameDTO(10L, 6, 10, 1, "Anfitrion");
    publisher.playerJoined(dto);
    verify(messagingTemplate).convertAndSend("/topic/public-games/updated", dto);
  }
}
