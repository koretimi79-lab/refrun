package com.refrun.repository;

import com.refrun.domain.League;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface LeagueRepository extends JpaRepository<League, Long> {
    boolean existsByNameAndSeason(String name, String season);

    /** SELECT ... FOR UPDATE: a second request for the same league waits here until the first commits. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from League l where l.id = :id")
    Optional<League> findByIdForUpdate(Long id);
}
