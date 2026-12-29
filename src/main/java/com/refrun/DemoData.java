package com.refrun;

import com.refrun.service.GameService;
import com.refrun.service.LeagueService;
import com.refrun.service.OfficialService;
import com.refrun.web.dto.Requests.AssignOfficials;
import com.refrun.web.dto.Requests.CreateLeague;
import com.refrun.web.dto.Requests.CreateOfficial;
import com.refrun.web.dto.Requests.CreatePlayer;
import com.refrun.web.dto.Requests.CreateTeam;
import com.refrun.web.dto.Requests.GenerateSchedule;
import com.refrun.web.dto.Requests.RecordScore;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Creates one made-up league on startup when the "demo" profile is on and the database is empty. */
@Component
@Profile("demo")
public class DemoData implements CommandLineRunner {
    private final LeagueService leagues;
    private final OfficialService officials;
    private final GameService games;

    public DemoData(LeagueService leagues, OfficialService officials, GameService games) {
        this.leagues = leagues;
        this.officials = officials;
        this.games = games;
    }

    @Override
    public void run(String... args) {
        if (!leagues.listLeagues().isEmpty()) {
            return;
        }
        Long leagueId = leagues.createLeague(
                new CreateLeague("Demo Basketball League", "Basketball", "Spring 2027", 60)).id();
        for (String name : List.of("Red Hawks", "Blue Storm", "Gold Rush", "Green Machine")) {
            Long teamId = leagues.addTeam(leagueId, new CreateTeam(name)).id();
            leagues.addPlayer(teamId, new CreatePlayer(name + " Captain"));
        }
        for (String name : List.of("Alex Demo", "Jordan Demo", "Sam Demo")) {
            officials.create(new CreateOfficial(name, 3));
        }
        var schedule = games.generateSchedule(leagueId, new GenerateSchedule(
                LocalDateTime.of(2027, 1, 19, 18, 0), List.of("Court 1", "Court 2"), 7));
        games.assignOfficials(leagueId, new AssignOfficials(1));
        games.recordScore(schedule.get(0).id(), new RecordScore(52, 47));
        games.recordScore(schedule.get(1).id(), new RecordScore(40, 40));
    }
}
