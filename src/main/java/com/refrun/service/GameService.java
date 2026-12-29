package com.refrun.service;

import com.refrun.domain.Game;
import com.refrun.domain.GameStatus;
import com.refrun.domain.League;
import com.refrun.domain.Official;
import com.refrun.domain.Team;
import com.refrun.error.ConflictException;
import com.refrun.error.NotFoundException;
import com.refrun.repository.GameRepository;
import com.refrun.repository.LeagueRepository;
import com.refrun.repository.OfficialRepository;
import com.refrun.repository.TeamRepository;
import com.refrun.service.RoundRobinScheduler.Pairing;
import com.refrun.web.dto.Requests.AssignOfficials;
import com.refrun.web.dto.Requests.GenerateSchedule;
import com.refrun.web.dto.Requests.RecordScore;
import com.refrun.web.dto.Responses.GameResponse;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The schedule: generating it, staffing it with officials, and recording scores. */
@Service
@Transactional(readOnly = true)
public class GameService {
    private static final int DEFAULT_DAYS_BETWEEN_ROUNDS = 7;
    private static final int DEFAULT_OFFICIALS_PER_GAME = 1;

    private final LeagueRepository leagues;
    private final TeamRepository teams;
    private final GameRepository games;
    private final OfficialRepository officials;
    private final RoundRobinScheduler scheduler;
    private final OfficialAssigner assigner;

    public GameService(LeagueRepository leagues, TeamRepository teams, GameRepository games,
                       OfficialRepository officials, RoundRobinScheduler scheduler, OfficialAssigner assigner) {
        this.leagues = leagues;
        this.teams = teams;
        this.games = games;
        this.officials = officials;
        this.scheduler = scheduler;
        this.assigner = assigner;
    }

    /**
     * Each round is played on one day. Games fill the locations first, then move to the next time slot.
     * With 2 locations, 60-minute games and an 18:00 start: 18:00, 18:00, 19:00, 19:00, ...
     */
    @Transactional
    public List<GameResponse> generateSchedule(Long leagueId, GenerateSchedule request) {
        League league = lockLeague(leagueId);
        if (games.existsByLeagueId(leagueId)) {
            throw new ConflictException("This league already has a schedule");
        }
        List<Team> leagueTeams = teams.findByLeagueIdOrderById(leagueId);
        if (leagueTeams.size() < 2) {
            throw new ConflictException("A schedule needs at least 2 teams");
        }

        List<String> locations = request.locations().stream().distinct().toList();
        int days = request.daysBetweenRounds() == null ? DEFAULT_DAYS_BETWEEN_ROUNDS : request.daysBetweenRounds();
        List<Game> schedule = new ArrayList<>();
        LocalDateTime roundStart = request.firstGameTime();
        for (List<Pairing<Team>> round : scheduler.roundRobin(leagueTeams)) {
            for (int i = 0; i < round.size(); i++) {
                int slot = i / locations.size();
                LocalDateTime start = roundStart.plusMinutes((long) slot * league.getGameMinutes());
                if (!start.toLocalDate().equals(roundStart.toLocalDate())) {
                    throw new ConflictException("A round does not fit in one day. Add locations or start earlier.");
                }
                schedule.add(new Game(league, round.get(i).home(), round.get(i).away(),
                        start, locations.get(i % locations.size())));
            }
            roundStart = roundStart.plusDays(days);
        }
        return games.saveAll(schedule).stream().map(GameResponse::from).toList();
    }

    public List<GameResponse> listGames(Long leagueId) {
        if (!leagues.existsById(leagueId)) {
            throw new NotFoundException("League", leagueId);
        }
        return games.findSchedule(leagueId).stream().map(GameResponse::from).toList();
    }

    public GameResponse getGame(Long id) {
        return GameResponse.from(findGame(id));
    }

    /** Can be called again to correct a score that was entered wrong. */
    @Transactional
    public GameResponse recordScore(Long gameId, RecordScore request) {
        Game game = findGame(gameId);
        game.recordScore(request.homeScore(), request.awayScore());
        return GameResponse.from(game); // Hibernate saves the change when the transaction commits
    }

    /** All or nothing: if any game cannot be staffed, the exception rolls back the whole transaction. */
    @Transactional
    public List<GameResponse> assignOfficials(Long leagueId, AssignOfficials request) {
        lockLeague(leagueId);
        List<Official> everyone = officials.findAllForUpdate();
        List<Game> schedule = games.findSchedule(leagueId);
        if (schedule.isEmpty()) {
            throw new ConflictException("Generate the schedule before assigning officials");
        }
        List<Game> toStaff = schedule.stream().filter(g -> g.getStatus() == GameStatus.SCHEDULED).toList();
        if (toStaff.isEmpty()) {
            return schedule.stream().map(GameResponse::from).toList();
        }

        // Officials work in several leagues, so look at everything they have in the same weeks.
        // The extra day in front catches a game that runs past midnight into the first week.
        LocalDateTime from = OfficialAssigner.weekOf(toStaff.getFirst()).minusDays(1).atStartOfDay();
        LocalDateTime to = OfficialAssigner.weekOf(toStaff.getLast()).plusWeeks(1).atStartOfDay();
        int perGame = request == null || request.officialsPerGame() == null
                ? DEFAULT_OFFICIALS_PER_GAME : request.officialsPerGame();
        assigner.assign(toStaff, everyone, games.findStaffedBetween(from, to), perGame);
        return schedule.stream().map(GameResponse::from).toList();
    }

    private League lockLeague(Long id) {
        return leagues.findByIdForUpdate(id).orElseThrow(() -> new NotFoundException("League", id));
    }

    private Game findGame(Long id) {
        return games.findById(id).orElseThrow(() -> new NotFoundException("Game", id));
    }
}
