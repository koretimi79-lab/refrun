package com.refrun.web;

import com.refrun.service.GameService;
import com.refrun.service.LeagueService;
import com.refrun.web.dto.Requests.AssignOfficials;
import com.refrun.web.dto.Requests.CreateLeague;
import com.refrun.web.dto.Requests.CreateTeam;
import com.refrun.web.dto.Requests.GenerateSchedule;
import com.refrun.web.dto.Responses.GameResponse;
import com.refrun.web.dto.Responses.LeagueResponse;
import com.refrun.web.dto.Responses.StandingResponse;
import com.refrun.web.dto.Responses.TeamResponse;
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
@RequestMapping("/api/leagues")
@Tag(name = "Leagues")
public class LeagueController {
    private final LeagueService leagueService;
    private final GameService gameService;

    public LeagueController(LeagueService leagueService, GameService gameService) {
        this.leagueService = leagueService;
        this.gameService = gameService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a league")
    public LeagueResponse create(@Valid @RequestBody CreateLeague request) {
        return leagueService.createLeague(request);
    }

    @GetMapping
    @Operation(summary = "List leagues")
    public List<LeagueResponse> list() {
        return leagueService.listLeagues();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one league")
    public LeagueResponse get(@PathVariable Long id) {
        return leagueService.getLeague(id);
    }

    @PostMapping("/{id}/teams")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a team (only before the schedule is generated)")
    public TeamResponse addTeam(@PathVariable Long id, @Valid @RequestBody CreateTeam request) {
        return leagueService.addTeam(id, request);
    }

    @GetMapping("/{id}/teams")
    @Operation(summary = "List a league's teams")
    public List<TeamResponse> teams(@PathVariable Long id) {
        return leagueService.listTeams(id);
    }

    @PostMapping("/{id}/schedule")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Generate the round-robin schedule")
    public List<GameResponse> schedule(@PathVariable Long id, @Valid @RequestBody GenerateSchedule request) {
        return gameService.generateSchedule(id, request);
    }

    @GetMapping("/{id}/games")
    @Operation(summary = "List a league's games with their officials")
    public List<GameResponse> games(@PathVariable Long id) {
        return gameService.listGames(id);
    }

    @PostMapping("/{id}/assign-officials")
    @Operation(summary = "Assign officials to every scheduled game that still needs them")
    public List<GameResponse> assignOfficials(@PathVariable Long id,
                                              @Valid @RequestBody(required = false) AssignOfficials request) {
        return gameService.assignOfficials(id, request);
    }

    @GetMapping("/{id}/standings")
    @Operation(summary = "Live standings: wins, then point differential, then head-to-head")
    public List<StandingResponse> standings(@PathVariable Long id) {
        return leagueService.standings(id);
    }
}
