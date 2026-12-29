package com.refrun.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.refrun.domain.League;
import com.refrun.domain.Team;
import com.refrun.error.ConflictException;
import com.refrun.repository.GameRepository;
import com.refrun.repository.LeagueRepository;
import com.refrun.repository.OfficialRepository;
import com.refrun.repository.TeamRepository;
import com.refrun.web.dto.Requests.GenerateSchedule;
import com.refrun.web.dto.Responses.GameResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the scheduling rules with mocked repositories, so no database is needed. */
class GameServiceTest {
    private static final LocalDateTime SIX_PM = LocalDateTime.of(2027, 1, 18, 18, 0);

    private final LeagueRepository leagues = mock();
    private final TeamRepository teams = mock();
    private final GameRepository games = mock();
    private final GameService service = new GameService(leagues, teams, games, mock(OfficialRepository.class),
            new RoundRobinScheduler(), new OfficialAssigner());
    private final League league = new League("Test", "Soccer", "Fall", 45);

    @BeforeEach
    void setUp() {
        when(leagues.findByIdForUpdate(1L)).thenReturn(Optional.of(league));
        when(games.saveAll(anyList())).thenAnswer(call -> call.getArgument(0));
    }

    private void leagueHasTeams(int count) {
        when(teams.findByLeagueIdOrderById(1L)).thenReturn(
                IntStream.range(0, count).mapToObj(i -> new Team("Team " + i, league)).toList());
    }

    @Test
    void gamesFillLocationsThenTimeSlotsThenWeeks() {
        leagueHasTeams(6); // 3 games per round

        List<GameResponse> schedule = service.generateSchedule(1L,
                new GenerateSchedule(SIX_PM, List.of("Field 1", "Field 2"), null));

        assertThat(schedule).hasSize(15);
        assertThat(schedule.subList(0, 4)).extracting(GameResponse::startTime).containsExactly(
                SIX_PM, SIX_PM, SIX_PM.plusMinutes(45), SIX_PM.plusDays(7));
        assertThat(schedule.subList(0, 4)).extracting(GameResponse::location).containsExactly(
                "Field 1", "Field 2", "Field 1", "Field 1");
    }

    @Test
    void repeatedLocationIsNotDoubleBooked() {
        leagueHasTeams(4);

        List<GameResponse> schedule = service.generateSchedule(1L,
                new GenerateSchedule(SIX_PM, List.of("Field 1", "Field 1"), null));

        assertThat(schedule.get(1).startTime()).isEqualTo(SIX_PM.plusMinutes(45));
    }

    @Test
    void secondScheduleIsRejected() {
        when(games.existsByLeagueId(1L)).thenReturn(true);
        assertRejected(SIX_PM, "already has a schedule");
    }

    @Test
    void oneTeamIsNotEnough() {
        leagueHasTeams(1);
        assertRejected(SIX_PM, "at least 2 teams");
    }

    @Test
    void roundThatRunsPastMidnightIsRejected() {
        leagueHasTeams(4);
        assertRejected(SIX_PM.withHour(23).withMinute(30), "does not fit in one day");
    }

    private void assertRejected(LocalDateTime firstGame, String message) {
        assertThatThrownBy(() -> service.generateSchedule(1L,
                new GenerateSchedule(firstGame, List.of("Field 1"), 7)))
                .isInstanceOf(ConflictException.class).hasMessageContaining(message);
        verify(games, never()).saveAll(anyList());
    }
}
