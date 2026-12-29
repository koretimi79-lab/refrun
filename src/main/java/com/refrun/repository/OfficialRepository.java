package com.refrun.repository;

import com.refrun.domain.Official;
import jakarta.persistence.LockModeType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface OfficialRepository extends JpaRepository<Official, Long> {
    /**
     * Locks the officials while they are being assigned. Without this, two leagues
     * assigning at the same moment could both book the same official.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Official o order by o.id")
    List<Official> findAllForUpdate();
}
