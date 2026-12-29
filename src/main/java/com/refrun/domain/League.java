package com.refrun.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class League {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String sport;
    private String season;
    /** How long one game takes. Used to space out games and to detect overlaps. */
    private int gameMinutes;

    protected League() {} // for JPA

    public League(String name, String sport, String season, int gameMinutes) {
        this.name = name;
        this.sport = sport;
        this.season = season;
        this.gameMinutes = gameMinutes;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getSport() { return sport; }
    public String getSeason() { return season; }
    public int getGameMinutes() { return gameMinutes; }
}
