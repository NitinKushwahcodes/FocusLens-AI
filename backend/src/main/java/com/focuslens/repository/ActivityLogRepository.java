package com.focuslens.repository;

import com.focuslens.entity.ActivityLog;
import com.focuslens.entity.Category;
import com.focuslens.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Repository
public interface ActivityLogRepository extends JpaRepository<ActivityLog, Long> {

    List<ActivityLog> findByUserAndCycleStartAtOrderByRecordedAtAsc(User user, Instant cycleStartAt);

    List<ActivityLog> findByUserAndCycleStartAtOrderByRecordedAtDesc(User user, Instant cycleStartAt);

    Page<ActivityLog> findByUser(User user, Pageable pageable);

    Page<ActivityLog> findByUserAndCycleStartAt(User user, Instant cycleStartAt, Pageable pageable);

    Page<ActivityLog> findByUserAndCategory(User user, Category category, Pageable pageable);

    Page<ActivityLog> findByUserAndCycleStartAtAndCategory(User user, Instant cycleStartAt, Category category, Pageable pageable);

    List<ActivityLog> findByUserAndRecordedAtBetweenOrderByRecordedAtAsc(User user, Instant start, Instant end);

    @Query("SELECT a.domain AS domain, COUNT(a) AS count, SUM(a.durationSeconds) AS totalSeconds " +
           "FROM ActivityLog a WHERE a.user = :user AND a.recordedAt >= :since " +
           "GROUP BY a.domain ORDER BY totalSeconds DESC")
    List<Object[]> findDomainStatsSince(@Param("user") User user, @Param("since") Instant since);

    @Query("SELECT a.category AS category, COUNT(a) AS count, SUM(a.durationSeconds) AS totalSeconds " +
           "FROM ActivityLog a WHERE a.user = :user AND a.recordedAt >= :since " +
           "GROUP BY a.category ORDER BY totalSeconds DESC")
    List<Object[]> findCategoryStatsSince(@Param("user") User user, @Param("since") Instant since);

    long countByUser(User user);

    void deleteByUser(User user);

    @Modifying(clearAutomatically = true)
    @Transactional
    @Query("UPDATE ActivityLog a SET a.screenshot = null WHERE a.screenshot.id IN (SELECT s.id FROM Screenshot s WHERE s.capturedAt < :cutoff)")
    int nullifyScreenshotReferencesBefore(@Param("cutoff") Instant cutoff);
}
