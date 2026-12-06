
package com.careertech.repo;

import com.careertech.model.CareerGoal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

public interface CareerGoalRepository extends JpaRepository<CareerGoal, Long> {

    Optional<CareerGoal> findFirstByUserId(String userId);

    @Transactional
    long deleteByUserId(String userId);
}
