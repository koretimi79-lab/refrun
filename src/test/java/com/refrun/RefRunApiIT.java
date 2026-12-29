package com.refrun;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Starts the whole app against a real Postgres in Docker and calls it over HTTP. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Testcontainers
class RefRunApiIT {
    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    private static final String SCHEDULE_BODY =
            """
            {"firstGameTime": "2027-01-18T18:00:00", "locations": ["Court 1", "Court 2"]}""";

    @Autowired TestRestTemplate http;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObjectMapper json;

    @BeforeEach
    void emptyTheDatabase() {
        jdbc.execute("TRUNCATE league, team, player, official, game, game_assignment RESTART IDENTITY");
    }

    // ---- helpers ----

    private record Reply(int status, JsonNode body) {}

    private Reply call(HttpMethod method, String path, String body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> r = http.exchange(path, method, new HttpEntity<>(body, headers), String.class);
        try {
            return new Reply(r.getStatusCode().value(), json.readTree(r.getBody() == null ? "null" : r.getBody()));
        } catch (Exception e) {
            throw new AssertionError("Not JSON: " + r.getBody(), e);
        }
    }

    private Reply post(String path, String body) {
        return call(HttpMethod.POST, path, body);
    }

    private Reply get(String path) {
        return call(HttpMethod.GET, path, null);
    }

    private long createLeague(String name, String... teams) {
        Reply league = post("/api/leagues", """
                {"name": "%s", "sport": "Basketball", "season": "Spring 2027"}""".formatted(name));
        assertThat(league.status()).isEqualTo(201);
        long id = league.body().get("id").asLong();
        for (String team : teams) {
            assertThat(addTeam(id, team).status()).isEqualTo(201);
        }
        return id;
    }

    private Reply addTeam(long leagueId, String name) {
        return post("/api/leagues/" + leagueId + "/teams", "{\"name\": \"" + name + "\"}");
    }

    private void createOfficial(String name, int maxGamesPerWeek) {
        assertThat(post("/api/officials", """
                {"name": "%s", "maxGamesPerWeek": %d}""".formatted(name, maxGamesPerWeek)).status()).isEqualTo(201);
    }

    private Reply schedule(long leagueId) {
        return post("/api/leagues/" + leagueId + "/schedule", SCHEDULE_BODY);
    }

    private Reply assign(long leagueId) {
        return post("/api/leagues/" + leagueId + "/assign-officials", null);
    }

    private int assignmentCount() {
        return jdbc.queryForObject("SELECT count(*) FROM game_assignment", Integer.class);
    }

    private int doubleBookings() {
        // Every game in these tests lasts 60 minutes.
        return jdbc.queryForObject("""
                SELECT count(*) FROM game_assignment a1
                JOIN game_assignment a2 ON a1.official_id = a2.official_id AND a1.game_id < a2.game_id
                JOIN game g1 ON g1.id = a1.game_id
                JOIN game g2 ON g2.id = a2.game_id
                WHERE g1.start_time < g2.start_time + interval '60 minutes'
                  AND g2.start_time < g1.start_time + interval '60 minutes'""", Integer.class);
    }

    // ---- tests ----

    @Test
    void fullSeasonFromTeamsToStandings() {
        long league = createLeague("Main", "Ants", "Bees", "Cats", "Dogs");
        createOfficial("Ref 1", 5);
        createOfficial("Ref 2", 5);

        assertThat(schedule(league).status()).isEqualTo(201);
        assertThat(assign(league).status()).isEqualTo(200);

        JsonNode games = get("/api/leagues/" + league + "/games").body();
        assertThat(games).hasSize(6).allSatisfy(g -> assertThat(g.get("officials")).hasSize(1));
        assertThat(doubleBookings()).isZero();

        // The alphabetically first team wins every game 2-0.
        for (JsonNode game : games) {
            boolean homeWins = game.at("/home/name").asText().compareTo(game.at("/away/name").asText()) < 0;
            Reply scored = call(HttpMethod.PATCH, "/api/games/" + game.get("id").asLong() + "/score",
                    homeWins ? "{\"homeScore\": 2, \"awayScore\": 0}" : "{\"homeScore\": 0, \"awayScore\": 2}");
            assertThat(scored.status()).isEqualTo(200);
            assertThat(scored.body().get("status").asText()).isEqualTo("FINAL");
        }

        JsonNode table = get("/api/leagues/" + league + "/standings").body();
        assertThat(table.findValuesAsText("name")).containsExactly("Ants", "Bees", "Cats", "Dogs");
        assertThat(table.findValuesAsText("wins")).containsExactly("3", "2", "1", "0");
        assertThat(table.findValuesAsText("pointDifferential")).containsExactly("6", "2", "-2", "-6");
    }

    @Test
    void correctingAScoreUpdatesTheStandings() {
        long league = createLeague("Main", "Ants", "Bees");
        long game = schedule(league).body().get(0).get("id").asLong();
        call(HttpMethod.PATCH, "/api/games/" + game + "/score", "{\"homeScore\": 1, \"awayScore\": 0}");
        call(HttpMethod.PATCH, "/api/games/" + game + "/score", "{\"homeScore\": 0, \"awayScore\": 1}");

        JsonNode winner = get("/api/leagues/" + league + "/standings").body().get(0);
        String awayTeam = get("/api/games/" + game).body().at("/away/name").asText();
        assertThat(winner.at("/team/name").asText()).isEqualTo(awayTeam);
        assertThat(winner.get("wins").asInt()).isEqualTo(1);
        assertThat(winner.get("losses").asInt()).isZero();
    }

    @Test
    void playersAndListsWork() {
        long league = createLeague("Main", "Ants");
        long team = get("/api/leagues/" + league + "/teams").body().get(0).get("id").asLong();
        createOfficial("Ref", 2);

        assertThat(post("/api/teams/" + team + "/players", "{\"name\": \"Pat\"}").status()).isEqualTo(201);

        assertThat(get("/api/teams/" + team + "/players").body().get(0).get("name").asText()).isEqualTo("Pat");
        assertThat(get("/api/leagues").body()).hasSize(1);
        assertThat(get("/api/leagues/" + league).body().get("gameMinutes").asInt()).isEqualTo(60);
        assertThat(get("/api/officials").body()).hasSize(1);
    }

    @Test
    void failedAssignmentSavesNothing() {
        long league = createLeague("Main", "Ants", "Bees", "Cats", "Dogs"); // 2 games at 6 PM each week
        createOfficial("Only ref", 5);
        schedule(league);

        Reply reply = assign(league);

        assertThat(reply.status()).isEqualTo(409);
        assertThat(reply.body().get("detail").asText()).startsWith("No official is available for");
        assertThat(assignmentCount()).isZero();
    }

    @Test
    void assigningTwiceChangesNothing() {
        long league = createLeague("Main", "Ants", "Bees");
        createOfficial("Ref 1", 5);
        createOfficial("Ref 2", 5);
        schedule(league);
        assign(league);

        assertThat(assign(league).status()).isEqualTo(200);
        assertThat(assignmentCount()).isEqualTo(1);
    }

    @Test
    void officialsPerGameCanBeChosen() {
        long league = createLeague("Main", "Ants", "Bees");
        createOfficial("Ref 1", 5);
        createOfficial("Ref 2", 5);
        schedule(league);

        Reply reply = post("/api/leagues/" + league + "/assign-officials", "{\"officialsPerGame\": 2}");

        assertThat(reply.body().get(0).get("officials")).hasSize(2);
    }

    /** All leagues play at the same times, so without the lock on officials they would grab the same people. */
    @Test
    void leaguesAssigningAtTheSameTimeDoNotDoubleBookAnyone() throws Exception {
        List<Callable<Reply>> requests = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            long league = createLeague("League " + i, "Ants", "Bees");
            createOfficial("Ref " + i, 5);
            schedule(league);
            requests.add(() -> assign(league));
        }

        try (ExecutorService pool = Executors.newFixedThreadPool(4)) {
            for (var result : pool.invokeAll(requests)) {
                assertThat(result.get().status()).isEqualTo(200);
            }
        }

        assertThat(assignmentCount()).isEqualTo(4);
        assertThat(doubleBookings()).isZero();
    }

    @Test
    void invalidInputReturns400() {
        Reply blank = post("/api/leagues", "{\"name\": \" \", \"sport\": \"Soccer\", \"season\": \"Fall\"}");
        assertThat(blank.status()).isEqualTo(400);
        assertThat(blank.body().at("/errors/name").asText()).isNotEmpty();

        assertThat(post("/api/leagues", "{not json").status()).isEqualTo(400);
        assertThat(get("/api/leagues/abc").status()).isEqualTo(400);

        long league = createLeague("Main", "Ants", "Bees");
        long game = schedule(league).body().get(0).get("id").asLong();
        assertThat(call(HttpMethod.PATCH, "/api/games/" + game + "/score",
                "{\"homeScore\": -1, \"awayScore\": 0}").status()).isEqualTo(400);
        assertThat(call(HttpMethod.PATCH, "/api/games/" + game + "/score",
                "{\"homeScore\": 1}").status()).isEqualTo(400);
    }

    @Test
    void unknownIdsReturn404() {
        for (String path : List.of("/api/leagues/99", "/api/leagues/99/teams", "/api/leagues/99/games",
                "/api/leagues/99/standings", "/api/teams/99/players", "/api/games/99")) {
            assertThat(get(path).status()).as(path).isEqualTo(404);
        }
        assertThat(schedule(99).status()).isEqualTo(404);
        assertThat(assign(99).status()).isEqualTo(404);
        assertThat(addTeam(99, "Ants").status()).isEqualTo(404);
        assertThat(post("/api/teams/99/players", "{\"name\": \"Pat\"}").status()).isEqualTo(404);
    }

    @Test
    void conflictsReturn409() {
        long league = createLeague("Main", "Ants");
        assertThat(post("/api/leagues", """
                {"name": "Main", "sport": "Basketball", "season": "Spring 2027"}""").status()).isEqualTo(409);
        assertThat(addTeam(league, "Ants").status()).isEqualTo(409);
        assertThat(schedule(league).status()).as("only one team").isEqualTo(409);
        assertThat(assign(league).status()).as("no schedule yet").isEqualTo(409);

        addTeam(league, "Bees");
        assertThat(schedule(league).status()).isEqualTo(201);
        assertThat(schedule(league).status()).as("second schedule").isEqualTo(409);
        assertThat(addTeam(league, "Cats").status()).as("late team").isEqualTo(409);
    }

    @Test
    void databaseItselfRejectsBadGames() {
        createLeague("One", "Ants", "Bees");  // league 1, teams 1 and 2
        createLeague("Two", "Cats");          // league 2, team 3
        String insert = "INSERT INTO game (league_id, home_team_id, away_team_id, start_time, location) "
                + "VALUES (1, ?, ?, now(), 'Court 1')";

        assertThatThrownBy(() -> jdbc.update(insert, 1, 1)).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update(insert, 1, 3)).isInstanceOf(DataIntegrityViolationException.class);
        assertThat(jdbc.update(insert, 1, 2)).isEqualTo(1);
    }

    @Test
    void swaggerDocumentsTheApi() {
        assertThat(get("/v3/api-docs").body().get("paths").has("/api/leagues/{id}/standings")).isTrue();
        assertThat(http.getForEntity("/swagger-ui.html", String.class).getStatusCode().is2xxSuccessful()).isTrue();
    }
}
