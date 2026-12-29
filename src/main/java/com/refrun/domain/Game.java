package com.refrun.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
public class Game {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private League league;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "home_team_id")
    private Team home;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "away_team_id")
    private Team away;
    private LocalDateTime startTime;
    private String location;
    private Integer homeScore;
    private Integer awayScore;
    @Enumerated(EnumType.STRING)
    private GameStatus status = GameStatus.SCHEDULED;
    @ManyToMany
    @JoinTable(name = "game_assignment",
            joinColumns = @JoinColumn(name = "game_id"),
            inverseJoinColumns = @JoinColumn(name = "official_id"))
    private Set<Official> officials = new LinkedHashSet<>();

    protected Game() {} // for JPA

    public Game(League league, Team home, Team away, LocalDateTime startTime, String location) {
        this.league = league;
        this.home = home;
        this.away = away;
        this.startTime = startTime;
        this.location = location;
    }

    /** Scores and status always change together, so there are no separate setters. */
    public void recordScore(int homeScore, int awayScore) {
        this.homeScore = homeScore;
        this.awayScore = awayScore;
        this.status = GameStatus.FINAL;
    }

    public LocalDateTime getEndTime() {
        return startTime.plusMinutes(league.getGameMinutes());
    }

    /** Back-to-back games (one ends exactly when the next starts) do not overlap. */
    public boolean overlaps(Game other) {
        return startTime.isBefore(other.getEndTime()) && other.startTime.isBefore(getEndTime());
    }

    public Long getId() { return id; }
    public League getLeague() { return league; }
    public Team getHome() { return home; }
    public Team getAway() { return away; }
    public LocalDateTime getStartTime() { return startTime; }
    public String getLocation() { return location; }
    public Integer getHomeScore() { return homeScore; }
    public Integer getAwayScore() { return awayScore; }
    public GameStatus getStatus() { return status; }
    public Set<Official> getOfficials() { return officials; }
}
