package com.example.leaveapplication.repository;

import com.example.leaveapplication.entity.LeaveAudit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LeaveAuditRepository extends JpaRepository<LeaveAudit, Long> {
    List<LeaveAudit> findByLeaveRequestIdOrderByChangedAtAsc(Long leaveRequestId);
}
