package com.example.leaveapplication.repository;

import com.example.leaveapplication.entity.LeaveBalance;
import com.example.leaveapplication.entity.LeaveType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LeaveBalanceRepository extends JpaRepository<LeaveBalance, Long> {
    Optional<LeaveBalance> findByEmployeeIdAndLeaveType(Long employeeId, LeaveType leaveType);
    List<LeaveBalance> findByEmployeeIdOrderByLeaveType(Long employeeId);
}
