package com.example.thief_king.service.visibility;

import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.Hand;
import com.example.thief_king.model.entity.partida.Round;

import java.util.List;

@FunctionalInterface
public interface CardVisibilityPolicy {
    List<Card> getVisibleCards(int playerIndex, Hand hand, Round round);
}