package web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class GameController {
    private final GameService games;

    public GameController(GameService games) {
        this.games = games;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }

    @PostMapping("/games")
    public GameService.GameView start(@RequestBody StartGameRequest request) {
        return games.start(request.name());
    }

    @PostMapping("/games/{id}/answer")
    public GameService.GameView answer(@PathVariable UUID id, @RequestBody AnswerRequest request) {
        return games.answer(id, request.answer());
    }

    public record StartGameRequest(String name) { }
    public record AnswerRequest(String answer) { }
}

@RestControllerAdvice
class GameExceptionHandler {
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(GameNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(GameNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Game not found."));
    }

    @ExceptionHandler(GameCapacityException.class)
    public ResponseEntity<Map<String, String>> capacityReached(GameCapacityException exception) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("message", "The game server is busy. Please try again shortly."));
    }
}

class GameNotFoundException extends RuntimeException { }

class GameCapacityException extends RuntimeException { }
