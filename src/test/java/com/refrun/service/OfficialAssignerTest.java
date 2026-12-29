package com.refrun.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.refrun.domain.Game;
import com.refrun.domain.League;
import com.refrun.domain.Official;
import com.refrun.domain.Team;
import com.refrun.error.ConflictException;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class OfficialAssignerTest {
    private static final LocalDateTime MONDAY_6PM = LocalDateTime.of(2027, 1, 18, 18, 0);

    private final OfficialAssigner assigner = new OfficialAssigner();
    private final League league = new League("Test", "Basketball", "Spring", 60);
    private final Team home = new Team("Home", league);
    private final Team away = new Team("Away", league);

    private Game gameAt(LocalDateTime start) {
        return new Game(league, home, away, start, "Court 1");
    }

    @Test
    void sameTimeGamesGetDifferentOfficials() {
        Game g1 = gameAt(MONDAY_6PM), g2 = gameAt(MONDAY_6PM);

        assigner.assign(List.of(g1, g2), List.of(new Official("A", 5), new Official("B", 5)), List.of(), 1);

        assertThat(g1.getOfficials()).hasSize(1).doesNotContainAnyElementsOf(g2.getOfficials());
    }

    @Test
    void partlyOverlappingGamesConflict() {
        List<Game> games = List.of(gameAt(MONDAY_6PM), gameAt(MONDAY_6PM.plusMinutes(59)));

        assertThatThrownBy(() -> assigner.assign(games, List.of(new Official("A", 5)), List.of(), 1))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("No official is available for Home vs Away at 2027-01-18T18:59");
    }

    @Test
    void backToBackGamesDoNotConflict() {
        Official a = new Official("A", 5);
        Game g1 = gameAt(MONDAY_6PM), g2 = gameAt(MONDAY_6PM.plusMinutes(60));

        assigner.assign(List.of(g1, g2), List.of(a), List.of(), 1);

        assertThat(g1.getOfficials()).containsExactly(a);
        assertThat(g2.getOfficials()).containsExactly(a);
    }

    @Test
    void workloadIsBalanced() {
        Official a = new Official("A", 9), b = new Official("B", 9), c = new Official("C", 9);
        List<Game> games = List.of(gameAt(MONDAY_6PM), gameAt(MONDAY_6PM.plusHours(1)),
                gameAt(MONDAY_6PM.plusHours(2)), gameAt(MONDAY_6PM.plusHours(3)),
                gameAt(MONDAY_6PM.plusHours(4)), gameAt(MONDAY_6PM.plusHours(5)));

        assigner.assign(games, List.of(a, b, c), List.of(), 1);

        assertThat(List.of(a, b, c)).allSatisfy(o ->
                assertThat(games.stream().filter(g -> g.getOfficials().contains(o))).hasSize(2));
    }

    @Test
    void weeklyLimitIsEnforced() {
        List<Game> games = List.of(gameAt(MONDAY_6PM), gameAt(MONDAY_6PM.plusDays(6))); // Monday and Sunday

        assertThatThrownBy(() -> assigner.assign(games, List.of(new Official("A", 1)), List.of(), 1))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void weeklyLimitResetsOnMonday() {
        Official a = new Official("A", 1);
        Game sunday = gameAt(MONDAY_6PM.plusDays(6)), nextMonday = gameAt(MONDAY_6PM.plusDays(7));

        assigner.assign(List.of(sunday, nextMonday), List.of(a), List.of(), 1);

        assertThat(nextMonday.getOfficials()).containsExactly(a);
    }

    @Test
    void gamesInOtherLeaguesCount() {
        Official busy = new Official("Busy", 5), free = new Official("Free", 5);
        Game otherLeague = gameAt(MONDAY_6PM);
        otherLeague.getOfficials().add(busy);
        Game game = gameAt(MONDAY_6PM);

        assigner.assign(List.of(game), List.of(busy, free), List.of(otherLeague), 1);

        assertThat(game.getOfficials()).containsExactly(free);
    }

    @Test
    void onlyMissingOfficialsAreAdded() {
        Official a = new Official("A", 5), b = new Official("B", 5);
        Game game = gameAt(MONDAY_6PM);
        game.getOfficials().add(a);

        assigner.assign(List.of(game), List.of(a, b), List.of(game), 2);

        assertThat(game.getOfficials()).containsExactly(a, b);
    }

    @Test
    void noOfficialsAtAllIsAConflict() {
        assertThatThrownBy(() -> assigner.assign(List.of(gameAt(MONDAY_6PM)), List.of(), List.of(), 1))
                .isInstanceOf(ConflictException.class);
    }

    /**
     * Known limit of the greedy approach. A can work 1 game this week, B can work 2.
     * Greedy gives the first game to A, and then the two games at 8 PM need both A and B, but A is used up.
     * Giving the first game to B would have worked. Solving this in general needs backtracking or a
     * matching/flow algorithm.
     */
    @Test
    void greedyCanMissAValidArrangement() {
        Official a = new Official("A", 1), b = new Official("B", 2);
        List<Game> games = List.of(gameAt(MONDAY_6PM),
                gameAt(MONDAY_6PM.plusHours(2)), gameAt(MONDAY_6PM.plusHours(2)));

        assertThatThrownBy(() -> assigner.assign(games, List.of(a, b), List.of(), 1))
                .isInstanceOf(ConflictException.class);
    }
}
