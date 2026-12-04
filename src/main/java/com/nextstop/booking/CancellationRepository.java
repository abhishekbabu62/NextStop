package com.nextstop.booking;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CancellationRepository extends JpaRepository<CancellationRecord,Long> {
    List<CancellationRecord> findTop200ByOrderByCancelledAtDesc();
}
