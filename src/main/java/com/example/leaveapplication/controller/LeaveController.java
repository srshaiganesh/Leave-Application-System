package com.example.leaveapplication.controller;

import com.example.leaveapplication.dto.*;
import com.example.leaveapplication.service.LeaveServiceImpl;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/leaves")
public class LeaveController {
    private final LeaveServiceImpl leaveService;

    public LeaveController(LeaveServiceImpl leaveService) { this.leaveService = leaveService; }

    @PostMapping("/employees/{employeeId}")
    @ResponseStatus(HttpStatus.CREATED)
    public LeaveResponse apply(@PathVariable Long employeeId, @Valid @RequestBody LeaveApplicationRequest request) {
        return leaveService.apply(employeeId, request);
    }

    @GetMapping("/employees/{employeeId}/history")
    public List<LeaveResponse> history(@PathVariable Long employeeId) {
        return leaveService.history(employeeId);
    }

    @GetMapping("/pending")
    public List<LeaveResponse> pending() { return leaveService.pending(); }

    @PostMapping("/{leaveId}/approve")
    public LeaveResponse approve(@PathVariable Long leaveId, @Valid @RequestBody DecisionRequest request) {
        return leaveService.approve(leaveId, request.managerId());
    }

    @PostMapping("/{leaveId}/reject")
    public LeaveResponse reject(@PathVariable Long leaveId, @Valid @RequestBody DecisionRequest request) {
        return leaveService.reject(leaveId, request.managerId());
    }

    @PostMapping("/{leaveId}/cancel")
    public LeaveResponse cancel(@PathVariable Long leaveId, @RequestParam Long employeeId) {
        return leaveService.cancel(leaveId, employeeId);
    }

    @GetMapping("/{leaveId}/audit")
    public List<LeaveAuditResponse> audit(@PathVariable Long leaveId) { return leaveService.audit(leaveId); }
}
