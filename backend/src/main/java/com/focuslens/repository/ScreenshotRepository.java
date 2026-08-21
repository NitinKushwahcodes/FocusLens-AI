package com.focuslens.repository;

import com.focuslens.entity.Screenshot;
import com.focuslens.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ScreenshotRepository extends JpaRepository<Screenshot, Long> {
    Optional<Screenshot> findByIdAndUser(Long id, User user);
    List<Screenshot> findByUserOrderByCapturedAtDesc(User user);
    void deleteByUser(User user);
}
