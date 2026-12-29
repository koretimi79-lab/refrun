package com.refrun.service;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Builds a round robin with the "circle method": every team plays every other team once.
 *
 * Put the teams in a list, pair first with last, second with second-to-last, and so on.
 * That is one round. Then keep the first entry fixed, rotate the others by one place, and repeat.
 */
@Component
public class RoundRobinScheduler {

    public record Pairing<T>(T home, T away) {}

    public <T> List<List<Pairing<T>>> roundRobin(List<T> teams) {
        List<T> circle = new ArrayList<>(teams);
        if (circle.size() % 2 == 1) {
            circle.add(0, null); // null = bye: whoever is paired with it rests this round
        }
        int n = circle.size();

        List<List<Pairing<T>>> rounds = new ArrayList<>();
        for (int r = 0; r < n - 1; r++) {
            List<Pairing<T>> round = new ArrayList<>();
            for (int i = 0; i < n / 2; i++) {
                T a = circle.get(i);
                T b = circle.get(n - 1 - i);
                if (a == null || b == null) {
                    continue;
                }
                // The first entry never moves, so without this swap it would be at home every round.
                // The other teams move through the home and away halves, so they balance out already.
                boolean swap = i == 0 && r % 2 == 1;
                round.add(swap ? new Pairing<>(b, a) : new Pairing<>(a, b));
            }
            rounds.add(round);
            circle.add(1, circle.remove(n - 1)); // rotate everyone except the first entry
        }
        return rounds;
    }
}
