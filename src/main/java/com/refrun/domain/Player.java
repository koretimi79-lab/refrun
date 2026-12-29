package com.refrun.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
public class Player {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    private Team team;

    protected Player() {} // for JPA

    public Player(String name, Team team) {
        this.name = name;
        this.team = team;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public Team getTeam() { return team; }
}
