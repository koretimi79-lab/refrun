package com.refrun.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
public class Team {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private League league;

    protected Team() {} // for JPA

    public Team(String name, League league) {
        this.name = name;
        this.league = league;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public League getLeague() { return league; }
}
