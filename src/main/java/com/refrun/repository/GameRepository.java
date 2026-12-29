package com.refrun.repository;

import com.refrun.domain.Game;
import com.refrun.domain.GameStatus;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** "join fetch" loads the related rows in the same query, which avoids one extra query per game. */
public interface GameRepository extends JpaRepository<Game, Long> {
    boolean existsByLeagueId(Long leagueId);

    List<Game> findByLeagueIdAndStatus(Long leagueId, GameStatus status);

    @Query("""
            select g from Game g
            join fetch g.league join fetch g.home join fetch g.away left join fetch g.officials
            where g.league.id = :leagueId
            order by g.startTime, g.id""")
    List<Game> findSchedule(Long leagueId);

    @Query("""
            select g from Game g
            join fetch g.league join fetch g.home join fetch g.away join fetch g.officials
            where g.startTime >= :from and g.startTime < :to""")
    List<Game> findStaffedBetween(LocalDateTime from, LocalDateTime to);
}
