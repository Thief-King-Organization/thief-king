package com.example.thief_king.config;

import com.example.thief_king.model.entity.lobby.Participation;
import com.example.thief_king.model.entity.lobby.ParticipationId;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameResult;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.model.enums.GameStateEnum;
import com.example.thief_king.model.enums.ScoringMethod;
import com.example.thief_king.repository.GameRepository;
import com.example.thief_king.repository.GameResultRepository;
import com.example.thief_king.repository.ParticipacionRepository;
import com.example.thief_king.repository.PlayerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Seeds sample game history data for development/testing.
 *
 * Only runs when the {@code dev} Spring profile is active AND the
 * {@code game_results} table is empty, so it is idempotent — safe to
 * restart as many times as needed.
 */
@Component
@Profile("dev")
public class GameHistorySeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(GameHistorySeeder.class);

    private final GameResultRepository gameResultRepository;
    private final GameRepository gameRepository;
    private final PlayerRepository playerRepository;
    private final ParticipacionRepository participacionRepository;
    private final PasswordEncoder passwordEncoder;

    public GameHistorySeeder(GameResultRepository gameResultRepository,
                             GameRepository gameRepository,
                             PlayerRepository playerRepository,
                             ParticipacionRepository participacionRepository,
                             PasswordEncoder passwordEncoder) {
        this.gameResultRepository = gameResultRepository;
        this.gameRepository = gameRepository;
        this.playerRepository = playerRepository;
        this.participacionRepository = participacionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (gameResultRepository.count() > 0) {
            log.info("game_results table already has data — skipping seed");
            return;
        }

        log.info("Seeding game history data...");

        List<Player> players = getOrCreatePlayers();
        createSampleGamesAndResults(players);

        log.info("Game history seed complete — created games and results for {} players",
                players.size());
    }

    // ------------------------------------------------------------------
    // Players
    // ------------------------------------------------------------------

    /**
     * Returns existing players if any, otherwise creates a set of 4 demo
     * players so there is always someone to build games around.
     */
    private List<Player> getOrCreatePlayers() {
        List<Player> existing = playerRepository.findAll();
        if (!existing.isEmpty()) {
            log.info("Reusing {} existing player(s) for seed data", existing.size());
            return existing;
        }

        log.info("No players found — creating 4 demo players (password: demo1234)");

        String[][] demoData = {
                {"Alice",   "Wonder",  "alice@demo.com",   "AliceJugadora"},
                {"Bob",     "Builder", "bob@demo.com",     "BobPlayer"},
                {"Charlie", "Chaplin", "charlie@demo.com", "CharlieGamer"},
                {"Diana",   "Prince",  "diana@demo.com",   "DianaPrincess"},
        };

        String encoded = passwordEncoder.encode("demo1234");
        List<Player> players = new ArrayList<>();
        for (String[] row : demoData) {
            Player p = new Player(null, row[0], row[1], row[2], encoded, row[3]);
            players.add(playerRepository.save(p));
        }
        return players;
    }

    // ------------------------------------------------------------------
    // Games & Results
    // ------------------------------------------------------------------

    /**
     * Each element: { daysAgo, maxPlayers, [playerIdx, score, ranking][] }
     *
     * Four games spread across the last month so the "Mis Golpes" page has
     * enough variety to test filters, date ranges, and sorting.
     */
    private void createSampleGamesAndResults(List<Player> players) {
        LocalDateTime now = LocalDateTime.now();
        int codeSeq = 1000;

        List<GameDef> defs = List.of(
                new GameDef(7,  4, new int[][]{
                        {0, 120, 1}, {1,  95, 2}, {2, 80, 3}, {3, 65, 4}}),
                new GameDef(3,  3, new int[][]{
                        {1, 110, 1}, {0,  90, 2}, {3, 75, 3}}),
                new GameDef(14, 4, new int[][]{
                        {2, 130, 1}, {3, 100, 2}, {0, 85, 3}, {1, 70, 4}}),
                new GameDef(30, 4, new int[][]{
                        {3, 115, 1}, {2, 105, 2}, {1, 90, 3}, {0, 60, 4}})
        );

        for (GameDef def : defs) {
            LocalDateTime gameEnd   = now.minusDays(def.daysAgo);
            LocalDateTime gameStart = gameEnd.minusHours(2);
            String code = "DEMO" + (codeSeq++);

            int hostIdx = def.results[0][0];

            // --- Game ---
            Game game = Game.builder()
                    .codigo(code)
                    .esPrivada(false)
                    .maxJugadores(def.maxPlayers)
                    .estado(GameStateEnum.FINALIZADA)
                    .scoringMethod(ScoringMethod.CLASSIC)
                    .fechaCreacion(gameStart)
                    .rondaActual(10)
                    .turnoActual(0)
                    .endDate(gameEnd)
                    .anfitrion(players.get(hostIdx))
                    .build();

            game = gameRepository.save(game);

            // --- Participations ---
            for (int[] row : def.results) {
                Player p = players.get(row[0]);
                Participation participation = Participation.builder()
                        .id(new ParticipationId(p.getId(), game.getId()))
                        .player(p)
                        .game(game)
                        .isHost(p.getId().equals(players.get(hostIdx).getId()))
                        .build();
                participacionRepository.save(participation);
            }

            // --- Game Results ---
            List<GameResult> results = new ArrayList<>();
            for (int[] row : def.results) {
                Player p = players.get(row[0]);
                results.add(GameResult.builder()
                        .game(game)
                        .player(p)
                        .finalScore(row[1])
                        .ranking(row[2])
                        .endDate(gameEnd)
                        .build());
            }
            gameResultRepository.saveAll(results);

            log.debug("  Seeded game {} with {} result(s)", code, def.results.length);
        }
    }

    // ------------------------------------------------------------------
    // Internal helper
    // ------------------------------------------------------------------

    private record GameDef(int daysAgo, int maxPlayers, int[][] results) {}
}
