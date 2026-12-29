package com.refrun.service;

import com.refrun.domain.Game;
import com.refrun.domain.Official;
import com.refrun.error.ConflictException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Greedy assignment: go through the games in time order and give each one to the
 * available official who has the fewest games so far.
 *
 * It is fast and easy to explain, but it never goes back on a choice. So it can report
 * "no official available" when a cleverer arrangement exists (see OfficialAssignerTest).
 */
@Component
public class OfficialAssigner {

    /**
     * @param games            games to staff; officials are added to them directly
     * @param officials        everyone who can work, in tie-break order
     * @param staffedGames     games that already have officials, in any league
     * @param officialsPerGame how many officials each game needs in total
     */
    public void assign(List<Game> games, List<Official> officials, List<Game> staffedGames, int officialsPerGame) {
        Map<Official, List<Game>> bookings = new LinkedHashMap<>();
        officials.forEach(o -> bookings.put(o, new ArrayList<>()));
        for (Game game : staffedGames) {
            game.getOfficials().forEach(o -> bookings.get(o).add(game));
        }

        List<Game> inTimeOrder = new ArrayList<>(games);
        inTimeOrder.sort(Comparator.comparing(Game::getStartTime));
        for (Game game : inTimeOrder) {
            while (game.getOfficials().size() < officialsPerGame) {
                Official chosen = officials.stream()
                        .filter(o -> isAvailable(o, game, bookings.get(o)))
                        .min(Comparator.comparingInt(o -> bookings.get(o).size()))
                        .orElseThrow(() -> new ConflictException(
                                "No official is available for %s vs %s at %s. Nothing was assigned.".formatted(
                                        game.getHome().getName(), game.getAway().getName(), game.getStartTime())));
                game.getOfficials().add(chosen);
                bookings.get(chosen).add(game);
            }
        }
    }

    private boolean isAvailable(Official official, Game game, List<Game> booked) {
        // This also rules out the game itself, so nobody is assigned to one game twice.
        boolean busy = booked.stream().anyMatch(game::overlaps);
        long gamesThatWeek = booked.stream().filter(b -> weekOf(b).equals(weekOf(game))).count();
        return !busy && gamesThatWeek < official.getMaxGamesPerWeek();
    }

    /** Weeks run Monday to Sunday and are identified by their Monday. */
    static LocalDate weekOf(Game game) {
        return game.getStartTime().toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }
}
