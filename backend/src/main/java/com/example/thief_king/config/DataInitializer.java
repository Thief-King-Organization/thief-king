package com.example.thief_king.config;

import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.repository.PlayerRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class DataInitializer {

    private final PlayerRepository playerRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(PlayerRepository playerRepository,
                            PasswordEncoder passwordEncoder) {
        this.playerRepository = playerRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void onApplicationReady() {
        if (playerRepository.count() > 0) {
            return;
        }

        List<Player> players = List.of(
            new Player(null, "user",  "uno",  "user1@thiefking.com", passwordEncoder.encode("User1#tu"), "user1"),
            new Player(null, "user",  "dos",  "user2@thiefking.com", passwordEncoder.encode("User2#tu"), "user2"),
            new Player(null, "user",  "tres",  "user3@thiefking.com", passwordEncoder.encode("User3#tu"), "user3"),
            new Player(null, "user",  "cuatro",  "user4@thiefking.com", passwordEncoder.encode("User4#tu"), "user4"),
            new Player(null, "user",  "cinco",  "user5@thiefking.com", passwordEncoder.encode("User5#tu"), "user5"),
            new Player(null, "user",  "seis",  "user6@thiefking.com", passwordEncoder.encode("User6#tu"), "user6"),
            new Player(null, "user",  "siete",  "user7@thiefking.com", passwordEncoder.encode("User7#tu"), "user7"),
            new Player(null, "user",  "ocho",  "user8@thiefking.com", passwordEncoder.encode("User8#tu"), "user8")
        );

        playerRepository.saveAll(players);
    }
}
