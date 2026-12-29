package com.refrun.web.dto;

import com.refrun.domain.Game;
import com.refrun.domain.GameStatus;
import com.refrun.domain.League;
import com.refrun.domain.Official;
import com.refrun.domain.Player;
import com.refrun.domain.Team;
import com.refrun.service.StandingsCalculator.Standing;
import java.time.LocalDateTime;
import java.util.List;

/** Response bodies. Entities are never returned directly, so the API does not change when the tables do. */
public final class Responses {
    private Responses() {}

    public record LeagueResponse(Long id, String name, String sport, String season, int gameMinutes) {
        public static LeagueResponse from(League l) {
            return new LeagueResponse(l.getId(), l.getName(), l.getSport(), l.getSeason(), l.getGameMinutes());
        }
    }

    public record TeamResponse(Long id, String name) {
        public static TeamResponse from(Team t) {
            return new TeamResponse(t.getId(), t.getName());
        }
    }

    public record PlayerResponse(Long id, String name) {
        public static PlayerResponse from(Player p) {
            return new PlayerResponse(p.getId(), p.getName());
        }
    }

    public record OfficialResponse(Long id, String name, int maxGamesPerWeek) {
        public static OfficialResponse from(Official o) {
            return new OfficialResponse(o.getId(), o.getName(), o.getMaxGamesPerWeek());
        }
    }

    public record GameResponse(Long id, TeamResponse home, TeamResponse away, LocalDateTime startTime,
                               LocalDateTime endTime, String location, GameStatus status,
                               Integer homeScore, Integer awayScore, List<OfficialResponse> officials) {
        public static GameResponse from(Game g) {
            return new GameResponse(g.getId(), TeamResponse.from(g.getHome()), TeamResponse.from(g.getAway()),
                    g.getStartTime(), g.getEndTime(), g.getLocation(), g.getStatus(),
                    g.getHomeScore(), g.getAwayScore(),
                    g.getOfficials().stream().map(OfficialResponse::from).toList());
        }
    }

    public record StandingResponse(int rank, TeamResponse team, int wins, int losses, int ties,
                                   int pointsFor, int pointsAgainst, int pointDifferential) {
        public static StandingResponse from(Standing s) {
            return new StandingResponse(s.rank(), TeamResponse.from(s.team()), s.wins(), s.losses(), s.ties(),
                    s.pointsFor(), s.pointsAgainst(), s.pointDifferential());
        }
    }
}
