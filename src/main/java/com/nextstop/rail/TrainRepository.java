package com.nextstop.rail;

import java.util.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface TrainRepository extends JpaRepository<Train,Integer> {
    List<Train> findByActiveTrueOrderByDepartureTimeAsc();
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select t from Train t where t.trainNo=:id") Optional<Train> lockById(@Param("id") int id);
}
