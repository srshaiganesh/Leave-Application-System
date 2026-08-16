package com.example.leaveapplication.service;

import com.example.leaveapplication.dto.LeaveApplicationRequest;
import com.example.leaveapplication.dto.LeaveAuditResponse;
import com.example.leaveapplication.dto.LeaveBalanceResponse;
import com.example.leaveapplication.dto.LeaveResponse;

import java.util.List;

public interface LeaveService {
    public LeaveResponse apply(Long employeeId, LeaveApplicationRequest request);
    public LeaveResponse approve(Long leaveId, Long managerId);
    public LeaveResponse reject(Long leaveId, Long managerId);
    public LeaveResponse cancel(Long leaveId, Long employeeId);
    public List<LeaveResponse> history(Long employeeId);
    public List<LeaveResponse> pending();
    public List<LeaveAuditResponse> audit(Long leaveId);
    public List<LeaveBalanceResponse> balances(Long employeeId);

}
