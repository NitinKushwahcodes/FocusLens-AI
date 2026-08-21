package com.focuslens.repository;

import com.focuslens.entity.DailySummary;
import com.focuslens.entity.User;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface DailySummaryRepository extends JpaRepository<DailySummary, Long> {

    Optional<DailySummary> findByUserAndCycleStartAt(User user, Instant cycleStartAt);

    @Query("SELECT d FROM DailySummary d WHERE d.user = :user AND d.isComplete = true ORDER BY d.cycleStartAt DESC")
    List<DailySummary> findCompletedHistoryByUser(@Param("user") User user, Pageable pageable);

    @Query("SELECT d FROM DailySummary d WHERE d.user = :user ORDER BY d.cycleStartAt DESC")
    List<DailySummary> findAllByUserOrderByCycleStartAtDesc(@Param("user") User user, Pageable pageable);

    List<DailySummary> findByIsCompleteFalseAndCycleEndAtLessThanEqual(Instant now);

    void deleteByUser(User user);

    @Modifying
    @Transactional
    @Query("DELETE FROM DailySummary d WHERE d.cycleStartAt < :cutoff")
    int deleteByCycleStartAtBefore(@Param("cutoff") Instant cutoff);

    long countByCycleStartAtBefore(Instant cutoff);
}
