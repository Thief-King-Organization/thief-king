package com.example.thief_king.service.visibility;

import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.CardType;
import com.example.thief_king.model.entity.partida.Hand;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.repository.CardTypeRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@Service
public class HardcodedVisibilityStrategy implements CardVisibilityPolicy {

    private final CardTypeRepository tipoCartaRepository;

    public HardcodedVisibilityStrategy(CardTypeRepository tipoCartaRepository) {
        this.tipoCartaRepository = tipoCartaRepository;
    }

    @Override
    public List<Card> getVisibleCards(int playerIndex, Hand hand, Round round) {
        if (hand == null || hand.getCards() == null || hand.getCards().isEmpty()) {
            return new ArrayList<>();
        }

        List<Card> visibleCards = new ArrayList<>(hand.getCards());

        if (playerIndex == 0 && visibleCards != null && !visibleCards.isEmpty()) {
            CardType gata = tipoCartaRepository.findById("GATA_LADRONA")
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "No existe el tipo de carta NEGRO_14"
                ));

            visibleCards.set(
                0,
                Card.builder()
                    .id(-999)
                    .cardType(gata)
                    .build()
            );
        }

        if (playerIndex == 1 && visibleCards != null && !visibleCards.isEmpty()) {
            CardType widow1 = tipoCartaRepository.findById("VIUDA_NEGRA_1")
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "No existe el tipo de carta VIUDA_NEGRA_1"
                ));

            visibleCards.set(
                0,
                Card.builder()
                    .id(-999)
                    .cardType(widow1)
                    .build()
            );
        }

        if (playerIndex == 2 && visibleCards != null && !visibleCards.isEmpty()) {
            CardType gata = tipoCartaRepository.findById("VIUDA_NEGRA_2")
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "No existe el tipo de carta NEGRO_14"
                ));

            visibleCards.set(
                0,
                Card.builder()
                    .id(-999)
                    .cardType(gata)
                    .build()
            );
        }

        return visibleCards;
    }
}