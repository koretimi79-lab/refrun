package com.refrun.web;

import com.refrun.service.LeagueService;
import com.refrun.web.dto.Requests.CreatePlayer;
import com.refrun.web.dto.Responses.PlayerResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teams")
@Tag(name = "Teams")
public class TeamController {
    private final LeagueService leagueService;

    public TeamController(LeagueService leagueService) {
        this.leagueService = leagueService;
    }

    @PostMapping("/{id}/players")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a player to a team")
    public PlayerResponse addPlayer(@PathVariable Long id, @Valid @RequestBody CreatePlayer request) {
        return leagueService.addPlayer(id, request);
    }

    @GetMapping("/{id}/players")
    @Operation(summary = "List a team's players")
    public List<PlayerResponse> players(@PathVariable Long id) {
        return leagueService.listPlayers(id);
    }
}
