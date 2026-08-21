package com.focuslens.repository;

import com.focuslens.entity.Screenshot;
import com.focuslens.entity.User;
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
public interface ScreenshotRepository extends JpaRepository<Screenshot, Long> {
    Optional<Screenshot> findByIdAndUser(Long id, User user);
    List<Screenshot> findByUserOrderByCapturedAtDesc(User user);
    void deleteByUser(User user);

    @Modifying
    @Transactional
    @Query("DELETE FROM Screenshot s WHERE s.capturedAt < :cutoff")
    int deleteByCapturedAtBefore(@Param("cutoff") Instant cutoff);

    long countByCapturedAtBefore(Instant cutoff);
}
