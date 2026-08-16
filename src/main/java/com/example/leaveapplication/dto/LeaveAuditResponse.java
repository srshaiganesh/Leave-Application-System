package com.example.leaveapplication.dto;

import com.example.leaveapplication.entity.AuditAction;
import com.example.leaveapplication.entity.LeaveStatus;
import java.time.Instant;

public record LeaveAuditResponse(Long id, Long changedBy, LeaveStatus statusTo,
                                 AuditAction action, Instant changedAt) {}
