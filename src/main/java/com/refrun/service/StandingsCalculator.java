package com.refrun.service;

import com.refrun.domain.Game;
import com.refrun.domain.Team;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Ranks teams by wins, then point differential, then head-to-head. Expects FINAL games only. */
@Component
public class StandingsCalculator {

    public record Standing(int rank, Team team, int wins, int losses, int ties,
                           int pointsFor, int pointsAgainst) {
        public int pointDifferential() {
            return pointsFor - pointsAgainst;
        }
    }

    /** Running totals for one team. */
    private static class Totals {
        final Team team;
        int wins, losses, ties, pointsFor, pointsAgainst;
        int headToHead; // wins minus losses against the teams it is tied with

        Totals(Team team) {
            this.team = team;
        }

        void add(int scored, int allowed) {
            pointsFor += scored;
            pointsAgainst += allowed;
            if (scored > allowed) wins++;
            else if (scored < allowed) losses++;
            else ties++;
        }

        int differential() {
            return pointsFor - pointsAgainst;
        }

        boolean levelWith(Totals other) {
            return wins == other.wins && differential() == other.differential();
        }
    }

    public List<Standing> calculate(List<Team> teams, List<Game> finalGames) {
        Map<Team, Totals> totals = new LinkedHashMap<>();
        teams.forEach(t -> totals.put(t, new Totals(t)));
        for (Game g : finalGames) {
            totals.get(g.getHome()).add(g.getHomeScore(), g.getAwayScore());
            totals.get(g.getAway()).add(g.getAwayScore(), g.getHomeScore());
        }

        // 1. Sort by wins, then point differential.
        List<Totals> table = new ArrayList<>(totals.values());
        table.sort(Comparator.comparingInt((Totals t) -> t.wins).reversed()
                .thenComparing(Comparator.comparingInt(Totals::differential).reversed()));

        // 2. Break each group of level teams by their games against each other. This works on the whole
        //    group, not pair by pair: with A beat B, B beat C, C beat A, "who won the matchup?" has no
        //    consistent order, so it cannot be used as a sort comparator.
        List<Standing> result = new ArrayList<>();
        int start = 0;
        while (start < table.size()) {
            int end = start + 1;
            while (end < table.size() && table.get(end).levelWith(table.get(start))) {
                end++;
            }
            List<Totals> group = table.subList(start, end);
            breakTies(group, finalGames);
            addRanked(result, group);
            start = end;
        }
        return result;
    }

    private void breakTies(List<Totals> group, List<Game> finalGames) {
        Map<Team, Totals> inGroup = new LinkedHashMap<>();
        group.forEach(t -> inGroup.put(t.team, t));
        for (Game g : finalGames) {
            Totals home = inGroup.get(g.getHome());
            Totals away = inGroup.get(g.getAway());
            if (home != null && away != null) {
                int homeResult = Integer.compare(g.getHomeScore(), g.getAwayScore()); // 1, 0 or -1
                home.headToHead += homeResult;
                away.headToHead -= homeResult;
            }
        }
        // The name only keeps the order stable. It does not decide the rank.
        group.sort(Comparator.comparingInt((Totals t) -> t.headToHead).reversed()
                .thenComparing(t -> t.team.getName()));
    }

    /** Teams still level after head-to-head share a rank: 1, 1, 3. */
    private void addRanked(List<Standing> result, List<Totals> group) {
        int offset = result.size();
        int rank = 0;
        for (int i = 0; i < group.size(); i++) {
            Totals t = group.get(i);
            if (i == 0 || t.headToHead != group.get(i - 1).headToHead) {
                rank = offset + i + 1;
            }
            result.add(new Standing(rank, t.team, t.wins, t.losses, t.ties, t.pointsFor, t.pointsAgainst));
        }
    }
}
