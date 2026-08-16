package com.example.leaveapplication.dto;

import com.example.leaveapplication.entity.LeaveStatus;
import com.example.leaveapplication.entity.LeaveType;
import java.time.Instant;
import java.time.LocalDate;

public record LeaveResponse(
        Long id,
        Long employeeId,
        LeaveType leaveType,
        LocalDate startDate,
        LocalDate endDate,
        long requestedDays,
        String reason,
        LeaveStatus status,
        Instant appliedAt,
        Instant decidedAt,
        Long decidedBy) {}
