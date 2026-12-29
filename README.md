# RefRun

![CI](https://github.com/koretimi79-lab/refrun/actions/workflows/ci.yml/badge.svg)

RefRun is a REST API for running an intramural sports league. It generates a round-robin schedule,
assigns officials without time conflicts, records scores, and computes live standings.

**Stack:** Java 21, Spring Boot 3.5, PostgreSQL 16, Flyway, JUnit 5, Mockito, Testcontainers, Docker, GitHub Actions

**Live demo:** not deployed yet

## Run it

You need Docker. This starts Postgres and the API with a made-up sample league:

```
docker compose up --build
```

Open http://localhost:8080/swagger-ui.html, expand an endpoint, and click "Try it out".
`GET /api/leagues/1/standings` is a good first one.

To work on the code, run only the database in Docker and start the app from your IDE or terminal (needs JDK 21):

```
docker compose up -d db
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

On Windows, use `mvnw.cmd` instead of `./mvnw`. To start over with an empty database, run `docker compose down`.

## Test it

```
./mvnw test      # unit tests only, no Docker needed
./mvnw verify    # everything, including tests against a real Postgres (Docker must be running)
```

Result of `./mvnw verify` on 2026-12-29: 57 test cases passed (45 unit, 12 integration), 91% line coverage
and 88% branch coverage. The 57 cases come from 39 test methods, because the scheduler tests repeat
for 7 league sizes. The coverage report is written to `target/site/jacoco/index.html`.

## Endpoints

| Method | Path | What it does |
|---|---|---|
| POST, GET | `/api/leagues` | Create a league, list leagues |
| GET | `/api/leagues/{id}` | Get one league |
| POST, GET | `/api/leagues/{id}/teams` | Add a team, list teams |
| POST | `/api/leagues/{id}/schedule` | Generate the round-robin schedule |
| GET | `/api/leagues/{id}/games` | List games with their officials |
| POST | `/api/leagues/{id}/assign-officials` | Assign officials to scheduled games |
| GET | `/api/leagues/{id}/standings` | Live standings |
| POST, GET | `/api/teams/{id}/players` | Add a player, list players |
| POST, GET | `/api/officials` | Add an official, list officials |
| GET | `/api/games/{id}` | Get one game |
| PATCH | `/api/games/{id}/score` | Record or correct the final score |

Errors are JSON with a `detail` message: 400 for bad input, 404 for an unknown id, 409 for a request that
clashes with current data (a second schedule, a duplicate team, no official available).

## How it works

Each request goes controller, service, repository, database. The three algorithms are separate classes with
no database code, so they can be tested by themselves.

- **Schedule** ([RoundRobinScheduler](src/main/java/com/refrun/service/RoundRobinScheduler.java)). The circle
  method: fix one team, rotate the rest, and pair across the circle. With n teams, every pair meets once in
  n-1 rounds. An odd number of teams gets a bye. Home and away counts never differ by more than one.
- **Officials** ([OfficialAssigner](src/main/java/com/refrun/service/OfficialAssigner.java)). Greedy: take games
  in time order and pick the free official with the fewest games who is under their weekly limit. Games in
  other leagues count too. If any game cannot be staffed, nothing is saved.
- **Standings** ([StandingsCalculator](src/main/java/com/refrun/service/StandingsCalculator.java)). Wins, then
  point differential, then head-to-head among the tied teams. Teams that are still level share a rank.

### Design choices

- **The database enforces the rules too.** Checks and foreign keys reject a team playing itself, a team from
  another league, and a FINAL game without scores, even if the Java code has a bug.
- **Locks prevent double booking.** Two leagues could assign officials at the same moment and both see the same
  person as free. The service locks the official rows first (`SELECT ... FOR UPDATE`). An integration test runs
  4 leagues at once, and removing the lock makes it fail with 6 double-booked pairs.
- **Standings are not stored.** They are computed from final scores on each request, so correcting a score
  can never leave them out of date.
- **Every league has a game length** (`gameMinutes`), because a start time alone cannot show whether two games overlap.

### Known limits

- There is no login, so anyone who can reach the API can change its data.
- Greedy assignment can report that no official is available when a different arrangement would work.
  `greedyCanMissAValidArrangement` in the tests shows a three-game example.
- Two different leagues can be scheduled at the same location and time. Only games within a league are kept apart.
- Lists are not paginated.

## Deploy to Render

1. Push this folder to its own GitHub repository.
2. In Render, choose New, then Blueprint, and pick the repository. `render.yaml` creates the API and database.
3. When it is live, open `/swagger-ui.html` on your Render URL and add the link at the top of this file.

According to [Render's docs](https://render.com/docs/free), free web services sleep after 15 minutes without
traffic and take about a minute to wake up, and free databases expire 30 days after creation.
