package com.nextstop.admin;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminAuditRepository extends JpaRepository<AdminAudit,Long> {
    List<AdminAudit> findTop200ByOrderByCreatedAtDesc();
}
