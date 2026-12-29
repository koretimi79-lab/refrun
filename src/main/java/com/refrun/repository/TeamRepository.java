package com.refrun.repository;

import com.refrun.domain.Team;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TeamRepository extends JpaRepository<Team, Long> {
    List<Team> findByLeagueIdOrderById(Long leagueId);

    boolean existsByLeagueIdAndName(Long leagueId, String name);
}
