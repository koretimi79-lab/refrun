package com.refrun.web;

import com.refrun.service.GameService;
import com.refrun.web.dto.Requests.RecordScore;
import com.refrun.web.dto.Responses.GameResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/games")
@Tag(name = "Games")
public class GameController {
    private final GameService gameService;

    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one game")
    public GameResponse get(@PathVariable Long id) {
        return gameService.getGame(id);
    }

    @PatchMapping("/{id}/score")
    @Operation(summary = "Record or correct the final score")
    public GameResponse recordScore(@PathVariable Long id, @Valid @RequestBody RecordScore request) {
        return gameService.recordScore(id, request);
    }
}
