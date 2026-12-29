package com.refrun.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.refrun.domain.Game;
import com.refrun.domain.League;
import com.refrun.domain.Team;
import com.refrun.service.StandingsCalculator.Standing;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class StandingsCalculatorTest {
    private final StandingsCalculator calculator = new StandingsCalculator();
    private final League league = new League("Test", "Soccer", "Fall", 60);
    private final Team a = new Team("A", league);
    private final Team b = new Team("B", league);
    private final Team c = new Team("C", league);
    private final Team d = new Team("D", league);

    private Game game(Team home, int homeScore, int awayScore, Team away) {
        Game game = new Game(league, home, away, LocalDateTime.of(2027, 1, 20, 18, 0), "Field 1");
        game.recordScore(homeScore, awayScore);
        return game;
    }

    private List<String> names(List<Standing> table) {
        return table.stream().map(s -> s.team().getName()).toList();
    }

    private List<Integer> ranks(List<Standing> table) {
        return table.stream().map(Standing::rank).toList();
    }

    @Test
    void addsUpWinsLossesAndPoints() {
        var table = calculator.calculate(List.of(a, b), List.of(game(a, 3, 1, b)));

        assertThat(table).containsExactly(
                new Standing(1, a, 1, 0, 0, 3, 1),
                new Standing(2, b, 0, 1, 0, 1, 3));
        assertThat(table.get(1).pointDifferential()).isEqualTo(-2);
    }

    @Test
    void tiedGameCountsAsATieForBothTeams() {
        var table = calculator.calculate(List.of(a, b), List.of(game(a, 2, 2, b)));

        assertThat(table).containsExactly(
                new Standing(1, a, 0, 0, 1, 2, 2),
                new Standing(1, b, 0, 0, 1, 2, 2));
    }

    @Test
    void winsComeBeforePointDifferential() {
        // A wins twice by 1. B wins once by 20.
        var table = calculator.calculate(List.of(b, a, c, d),
                List.of(game(a, 1, 0, c), game(a, 1, 0, d), game(b, 20, 0, c)));

        assertThat(names(table)).startsWith("A", "B");
    }

    @Test
    void pointDifferentialBreaksEqualWins() {
        var table = calculator.calculate(List.of(a, b, c, d),
                List.of(game(a, 2, 1, c), game(b, 5, 1, d)));

        assertThat(names(table)).startsWith("B", "A");
    }

    @Test
    void headToHeadBreaksEqualWinsAndDifferential() {
        // A and B both finish 1-1 with differential 0, and B beat A. By name alone, A would be first.
        var table = calculator.calculate(List.of(a, b, c, d),
                List.of(game(b, 2, 1, a), game(a, 2, 1, c), game(d, 2, 1, b)));

        assertThat(names(table)).containsExactly("D", "B", "A", "C");
        assertThat(ranks(table)).containsExactly(1, 2, 3, 4);
    }

    @Test
    void threeWayCycleSharesTheSameRank() {
        // A beat B, B beat C, C beat A, all by one point: nothing separates them.
        var table = calculator.calculate(List.of(c, a, b, d),
                List.of(game(a, 1, 0, b), game(b, 1, 0, c), game(c, 1, 0, a)));

        // D has 0 wins and has not played, so it is last.
        assertThat(names(table)).containsExactly("A", "B", "C", "D");
        assertThat(ranks(table)).containsExactly(1, 1, 1, 4);
    }

    @Test
    void teamsWithNoGamesAreStillListed() {
        assertThat(calculator.calculate(List.of(a, b), List.of())).hasSize(2);
    }
}
