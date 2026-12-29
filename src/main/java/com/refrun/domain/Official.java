package com.refrun.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Official {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private int maxGamesPerWeek;

    protected Official() {} // for JPA

    public Official(String name, int maxGamesPerWeek) {
        this.name = name;
        this.maxGamesPerWeek = maxGamesPerWeek;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public int getMaxGamesPerWeek() { return maxGamesPerWeek; }
}
