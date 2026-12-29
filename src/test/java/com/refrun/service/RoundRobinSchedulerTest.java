package com.refrun.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.refrun.service.RoundRobinScheduler.Pairing;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RoundRobinSchedulerTest {
    private final RoundRobinScheduler scheduler = new RoundRobinScheduler();

    private List<List<Pairing<Integer>>> scheduleFor(int teamCount) {
        return scheduler.roundRobin(IntStream.range(0, teamCount).boxed().toList());
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4, 5, 8, 9, 12})
    void everyPairPlaysExactlyOnce(int teamCount) {
        Set<Set<Integer>> pairs = new HashSet<>();
        int games = 0;
        for (var round : scheduleFor(teamCount)) {
            for (var game : round) {
                pairs.add(Set.of(game.home(), game.away())); // Set.of also fails if a team plays itself
                games++;
            }
        }
        int expected = teamCount * (teamCount - 1) / 2;
        assertThat(games).isEqualTo(expected);
        assertThat(pairs).hasSize(expected);
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4, 5, 8, 9, 12})
    void noTeamPlaysTwiceInOneRound(int teamCount) {
        for (var round : scheduleFor(teamCount)) {
            Set<Integer> seen = new HashSet<>();
            for (var game : round) {
                assertThat(seen.add(game.home())).isTrue();
                assertThat(seen.add(game.away())).isTrue();
            }
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4, 5, 8, 9, 12})
    void homeAndAwayGamesAreBalanced(int teamCount) {
        var games = scheduleFor(teamCount).stream().flatMap(List::stream).toList();
        for (int team = 0; team < teamCount; team++) {
            int t = team;
            long home = games.stream().filter(g -> g.home() == t).count();
            long away = games.stream().filter(g -> g.away() == t).count();
            assertThat(Math.abs(home - away)).as("team %d", t).isLessThanOrEqualTo(1);
        }
    }

    @Test
    void evenTeamCountNeedsOneRoundFewerThanTeams() {
        assertThat(scheduleFor(6)).hasSize(5).allSatisfy(round -> assertThat(round).hasSize(3));
    }

    @Test
    void oddTeamCountGivesOneByePerRound() {
        assertThat(scheduleFor(5)).hasSize(5).allSatisfy(round -> assertThat(round).hasSize(2));
    }
}
