package com.example.leaveapplication.dto;

import com.example.leaveapplication.entity.LeaveType;

public record LeaveBalanceResponse(LeaveType leaveType, int remainingDays) {}
