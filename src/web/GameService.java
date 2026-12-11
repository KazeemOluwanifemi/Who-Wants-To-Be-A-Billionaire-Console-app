package web;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GameService {
    private static final long[] PRIZES = {
            5_000, 10_000, 15_000, 20_000, 30_000,
            50_000, 100_000, 150_000, 250_000, 500_000,
            1_000_000, 2_000_000, 5_000_000, 10_000_000, 20_000_000
    };
    private static final int MAX_ACTIVE_GAMES = 5_000;
    private static final long GAME_TTL_MILLIS = 30 * 60 * 1_000L;

    private final List<QuizQuestion> questions;
    private final Map<UUID, Game> games = new ConcurrentHashMap<>();

    public GameService() {
        this.questions = loadQuestions();
        if (questions.size() < PRIZES.length) {
            throw new IllegalStateException("At least 15 quiz questions are required.");
        }
    }

    public synchronized GameView start(String name) {
        if (name == null || name.isBlank() || name.trim().length() > 30) {
            throw new IllegalArgumentException("Enter a name between 1 and 30 characters.");
        }
        expireInactiveGames();
        if (games.size() >= MAX_ACTIVE_GAMES) {
            throw new GameCapacityException();
        }
        List<QuizQuestion> shuffled = new ArrayList<>(questions);
        Collections.shuffle(shuffled);
        UUID id = UUID.randomUUID();
        Game game = new Game(id, name.trim(), shuffled);
        games.put(id, game);
        return view(game, "Good luck, " + game.name + "!");
    }

    public GameView answer(UUID id, String answer) {
        Game game = games.get(id);
        if (game == null) {
            throw new GameNotFoundException();
        }
        synchronized (game) {
            if (game.finished) {
                throw new IllegalArgumentException("This game has already ended.");
            }
            String selected = answer == null ? "" : answer.trim().toUpperCase();
            if (!List.of("A", "B", "C", "D").contains(selected)) {
                throw new IllegalArgumentException("Choose one of the answers A, B, C, or D.");
            }
            game.lastActivity = System.currentTimeMillis();

            QuizQuestion question = game.questions.get(game.index);
            if (question.correctOption.equals(selected)) {
                game.earned = PRIZES[game.index];
                if (game.index == 4 || game.index == 9) {
                    game.secured = game.earned;
                }
                game.index++;
                if (game.index == PRIZES.length) {
                    game.finished = true;
                    return view(game, "Congratulations! You won ₦20,000,000!");
                }
                return view(game, "Correct! Your current prize is ₦" + game.earned + ".");
            }

            game.earned = game.secured;
            game.finished = true;
            return view(game, "That answer was incorrect. You leave with ₦" + game.earned + ".");
        }
    }

    private GameView view(Game game, String message) {
        if (game.finished) {
            return new GameView(game.id, game.name, PRIZES.length, PRIZES.length,
                    null, Map.of(), game.earned, true, message);
        }
        QuizQuestion question = game.questions.get(game.index);
        Map<String, String> options = new LinkedHashMap<>();
        options.put("A", question.optionA);
        options.put("B", question.optionB);
        options.put("C", question.optionC);
        options.put("D", question.optionD);
        return new GameView(game.id, game.name, game.index + 1, PRIZES.length,
                question.question, options, game.earned, false, message);
    }

    private List<QuizQuestion> loadQuestions() {
        List<QuizQuestion> result = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new ClassPathResource("/trivia_quiz.csv").getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split(",", -1);
                if (fields.length == 6) {
                    result.add(new QuizQuestion(fields[0].trim(), fields[1].trim(), fields[2].trim(),
                            fields[3].trim(), fields[4].trim(), correctOption(fields)));
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not load trivia_quiz.csv.", e);
        }
        return List.copyOf(result);
    }

    private String correctOption(String[] fields) {
        String answer = fields[5].trim();
        for (int i = 1; i <= 4; i++) {
            if (fields[i].trim().equals(answer)) {
                return String.valueOf((char) ('A' + i - 1));
            }
        }
        throw new IllegalStateException("A quiz answer does not match any of its options.");
    }

    private void expireInactiveGames() {
        long cutoff = System.currentTimeMillis() - GAME_TTL_MILLIS;
        games.entrySet().removeIf(entry -> entry.getValue().lastActivity < cutoff);
    }

    public record GameView(
            UUID gameId,
            String name,
            int questionNumber,
            int totalQuestions,
            String question,
            Map<String, String> options,
            long earned,
            boolean finished,
            String message
    ) { }

    private record QuizQuestion(
            String question, String optionA, String optionB, String optionC, String optionD, String correctOption
    ) { }

    private static final class Game {
        private final UUID id;
        private final String name;
        private final List<QuizQuestion> questions;
        private int index;
        private long earned;
        private long secured;
        private boolean finished;
        private volatile long lastActivity = System.currentTimeMillis();

        private Game(UUID id, String name, List<QuizQuestion> questions) {
            this.id = id;
            this.name = name;
            this.questions = questions;
        }
    }

}
