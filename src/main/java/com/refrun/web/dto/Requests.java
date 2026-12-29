package com.refrun.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import java.util.List;

/** Request bodies. Optional number fields are Integer, and the services fill in the default. */
public final class Requests {
    private Requests() {}

    public record CreateLeague(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Size(max = 50) String sport,
            @NotBlank @Size(max = 50) String season,
            @Min(10) @Max(240) Integer gameMinutes) {}

    public record CreateTeam(@NotBlank @Size(max = 100) String name) {}

    public record CreatePlayer(@NotBlank @Size(max = 100) String name) {}

    public record CreateOfficial(
            @NotBlank @Size(max = 100) String name,
            @NotNull @Min(1) @Max(50) Integer maxGamesPerWeek) {}

    public record GenerateSchedule(
            @NotNull LocalDateTime firstGameTime,
            @NotEmpty List<@NotBlank @Size(max = 100) String> locations,
            @Min(1) @Max(30) Integer daysBetweenRounds) {}

    public record RecordScore(@NotNull @Min(0) Integer homeScore, @NotNull @Min(0) Integer awayScore) {}

    public record AssignOfficials(@Min(1) @Max(5) Integer officialsPerGame) {}
}
