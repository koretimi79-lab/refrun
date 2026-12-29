package com.refrun.service;

import com.refrun.domain.GameStatus;
import com.refrun.domain.League;
import com.refrun.domain.Player;
import com.refrun.domain.Team;
import com.refrun.error.ConflictException;
import com.refrun.error.NotFoundException;
import com.refrun.repository.GameRepository;
import com.refrun.repository.LeagueRepository;
import com.refrun.repository.PlayerRepository;
import com.refrun.repository.TeamRepository;
import com.refrun.web.dto.Requests.CreateLeague;
import com.refrun.web.dto.Requests.CreatePlayer;
import com.refrun.web.dto.Requests.CreateTeam;
import com.refrun.web.dto.Responses.LeagueResponse;
import com.refrun.web.dto.Responses.PlayerResponse;
import com.refrun.web.dto.Responses.StandingResponse;
import com.refrun.web.dto.Responses.TeamResponse;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Leagues, their teams and players, and the standings. */
@Service
@Transactional(readOnly = true)
public class LeagueService {
    private static final int DEFAULT_GAME_MINUTES = 60;

    private final LeagueRepository leagues;
    private final TeamRepository teams;
    private final PlayerRepository players;
    private final GameRepository games;
    private final StandingsCalculator standingsCalculator;

    public LeagueService(LeagueRepository leagues, TeamRepository teams, PlayerRepository players,
                         GameRepository games, StandingsCalculator standingsCalculator) {
        this.leagues = leagues;
        this.teams = teams;
        this.players = players;
        this.games = games;
        this.standingsCalculator = standingsCalculator;
    }

    @Transactional
    public LeagueResponse createLeague(CreateLeague request) {
        if (leagues.existsByNameAndSeason(request.name(), request.season())) {
            throw new ConflictException("League '%s' already exists for %s".formatted(request.name(), request.season()));
        }
        int minutes = request.gameMinutes() == null ? DEFAULT_GAME_MINUTES : request.gameMinutes();
        return LeagueResponse.from(leagues.save(
                new League(request.name(), request.sport(), request.season(), minutes)));
    }

    public List<LeagueResponse> listLeagues() {
        return leagues.findAll(Sort.by("id")).stream().map(LeagueResponse::from).toList();
    }

    public LeagueResponse getLeague(Long id) {
        return leagues.findById(id).map(LeagueResponse::from).orElseThrow(() -> new NotFoundException("League", id));
    }

    @Transactional
    public TeamResponse addTeam(Long leagueId, CreateTeam request) {
        // Locked so that a team cannot slip in while the schedule is being generated.
        League league = leagues.findByIdForUpdate(leagueId)
                .orElseThrow(() -> new NotFoundException("League", leagueId));
        if (games.existsByLeagueId(leagueId)) {
            throw new ConflictException("Teams cannot be added after the schedule is generated");
        }
        if (teams.existsByLeagueIdAndName(leagueId, request.name())) {
            throw new ConflictException("Team '%s' is already in this league".formatted(request.name()));
        }
        return TeamResponse.from(teams.save(new Team(request.name(), league)));
    }

    public List<TeamResponse> listTeams(Long leagueId) {
        requireLeague(leagueId);
        return teams.findByLeagueIdOrderById(leagueId).stream().map(TeamResponse::from).toList();
    }

    @Transactional
    public PlayerResponse addPlayer(Long teamId, CreatePlayer request) {
        Team team = teams.findById(teamId).orElseThrow(() -> new NotFoundException("Team", teamId));
        return PlayerResponse.from(players.save(new Player(request.name(), team)));
    }

    public List<PlayerResponse> listPlayers(Long teamId) {
        if (!teams.existsById(teamId)) {
            throw new NotFoundException("Team", teamId);
        }
        return players.findByTeamIdOrderById(teamId).stream().map(PlayerResponse::from).toList();
    }

    /** Calculated from the final scores on every request, so it can never be out of date. */
    public List<StandingResponse> standings(Long leagueId) {
        requireLeague(leagueId);
        return standingsCalculator.calculate(
                        teams.findByLeagueIdOrderById(leagueId),
                        games.findByLeagueIdAndStatus(leagueId, GameStatus.FINAL))
                .stream().map(StandingResponse::from).toList();
    }

    private void requireLeague(Long leagueId) {
        if (!leagues.existsById(leagueId)) {
            throw new NotFoundException("League", leagueId);
        }
    }
}
