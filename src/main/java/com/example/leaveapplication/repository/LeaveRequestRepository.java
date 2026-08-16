package com.example.leaveapplication.repository;

import com.example.leaveapplication.entity.LeaveRequest;
import com.example.leaveapplication.entity.LeaveStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {
    boolean existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            Long employeeId, Collection<LeaveStatus> statuses, LocalDate endDate, LocalDate startDate);

    boolean existsByEmployeeId(Long employeeId);

    List<LeaveRequest> findByEmployeeIdOrderByAppliedAtDesc(Long employeeId);
    List<LeaveRequest> findByStatusOrderByAppliedAtAsc(LeaveStatus status);
    List<LeaveRequest> findByIdInAndStatus(List<Long> ids, LeaveStatus status);
}
