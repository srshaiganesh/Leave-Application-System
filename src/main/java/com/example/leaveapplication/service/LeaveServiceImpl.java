package com.example.leaveapplication.service;

import com.example.leaveapplication.dto.*;
import com.example.leaveapplication.entity.*;
import com.example.leaveapplication.exception.BusinessRuleException;
import com.example.leaveapplication.exception.ResourceNotFoundException;
import com.example.leaveapplication.repository.LeaveAuditRepository;
import com.example.leaveapplication.repository.LeaveBalanceRepository;
import com.example.leaveapplication.repository.LeaveRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

@Service
public class LeaveServiceImpl implements LeaveService {
    private static final Set<LeaveStatus> BLOCKING_STATUSES = Set.of(LeaveStatus.APPROVED, LeaveStatus.PENDING);

    private final EmployeeServiceImpl employeeService;
    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveBalanceRepository balanceRepository;
    private final LeaveAuditRepository auditRepository;

    public LeaveServiceImpl(EmployeeServiceImpl employeeService,
                            LeaveRequestRepository leaveRequestRepository,
                            LeaveBalanceRepository balanceRepository,
                            LeaveAuditRepository auditRepository) {
        this.employeeService = employeeService;
        this.leaveRequestRepository = leaveRequestRepository;
        this.balanceRepository = balanceRepository;
        this.auditRepository = auditRepository;
    }

    @Transactional
    public LeaveResponse apply(Long employeeId, LeaveApplicationRequest request) {
        validateDates(request.startDate(), request.endDate());
        Employee employee = employeeService.findEmployee(employeeId);

        boolean overlaps = leaveRequestRepository
                .existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        employeeId, BLOCKING_STATUSES, request.endDate(), request.startDate());
        if (overlaps) {
            throw new BusinessRuleException("Leave dates overlap an existing APPROVED or PENDING leave request for employee " + employeeId);
        }

        long requestedDays = calculateDays(request.startDate(), request.endDate());
        LeaveBalance balance = balanceRepository.findByEmployeeIdAndLeaveType(employeeId, request.leaveType())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Leave balance not found for employee " + employeeId + " and type " + request.leaveType()));
        if (requestedDays > balance.getRemainingDays()) {
            throw new BusinessRuleException("Requested " + requestedDays + " day(s), but employee has only "
                    + balance.getRemainingDays() + " day(s) of " + request.leaveType() + " leave remaining");
        }

        LeaveRequest leave = new LeaveRequest(employee, request.leaveType(), request.startDate(),
                request.endDate(), request.reason(), LeaveStatus.PENDING, Instant.now());
        leave = leaveRequestRepository.save(leave);
        auditRepository.save(new LeaveAudit(leave, employeeId, LeaveStatus.PENDING, AuditAction.APPLIED, Instant.now()));
        return toResponse(leave);
    }

    @Transactional
    public LeaveResponse approve(Long leaveId, Long managerId) {
        LeaveRequest leave = getEntity(leaveId);
        requirePending(leave);
        employeeService.findEmployee(managerId);

        long requestedDays = calculateDays(leave.getStartDate(), leave.getEndDate());
        LeaveBalance balance = balanceRepository.findByEmployeeIdAndLeaveType(leave.getEmployee().getId(), leave.getLeaveType())
                .orElseThrow(() -> new ResourceNotFoundException("Leave balance not found"));
        if (requestedDays > balance.getRemainingDays()) {
            throw new BusinessRuleException("Cannot approve: employee has only " + balance.getRemainingDays()
                    + " day(s) of " + leave.getLeaveType() + " leave remaining");
        }

        balance.setRemainingDays(balance.getRemainingDays() - (int) requestedDays);
        leave.setStatus(LeaveStatus.APPROVED);
        leave.setDecidedAt(Instant.now());
        leave.setDecidedBy(managerId);
        auditRepository.save(new LeaveAudit(leave, managerId, LeaveStatus.APPROVED, AuditAction.APPROVED, Instant.now()));
        return toResponse(leaveRequestRepository.save(leave));
    }

    @Transactional
    public LeaveResponse reject(Long leaveId, Long managerId) {
        LeaveRequest leave = getEntity(leaveId);
        requirePending(leave);
        employeeService.findEmployee(managerId);
        leave.setStatus(LeaveStatus.REJECTED);
        leave.setDecidedAt(Instant.now());
        leave.setDecidedBy(managerId);
        auditRepository.save(new LeaveAudit(leave, managerId, LeaveStatus.REJECTED, AuditAction.REJECTED, Instant.now()));
        return toResponse(leaveRequestRepository.save(leave));
    }

    @Transactional
    public LeaveResponse cancel(Long leaveId, Long employeeId) {
        LeaveRequest leave = getEntity(leaveId);
        if (!leave.getEmployee().getId().equals(employeeId)) {
            throw new BusinessRuleException("Only the employee who submitted the leave request can cancel it");
        }
        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw new BusinessRuleException("Only PENDING leave requests can be cancelled");
        }
        leave.setStatus(LeaveStatus.CANCELLED);
        leave.setDecidedAt(Instant.now());
        leave.setDecidedBy(employeeId);
        auditRepository.save(new LeaveAudit(leave, employeeId, LeaveStatus.CANCELLED, AuditAction.CANCELLED, Instant.now()));
        return toResponse(leaveRequestRepository.save(leave));
    }

    @Transactional(readOnly = true)
    public List<LeaveResponse> history(Long employeeId) {
        employeeService.findEmployee(employeeId);
        return leaveRequestRepository.findByEmployeeIdOrderByAppliedAtDesc(employeeId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveResponse> pending() {
        return leaveRequestRepository.findByStatusOrderByAppliedAtAsc(LeaveStatus.PENDING).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveAuditResponse> audit(Long leaveId) {
        getEntity(leaveId);
        return auditRepository.findByLeaveRequestIdOrderByChangedAtAsc(leaveId).stream()
                .map(a -> new LeaveAuditResponse(a.getId(), a.getChangedBy(), a.getStatusTo(), a.getAction(), a.getChangedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveBalanceResponse> balances(Long employeeId) {
        employeeService.findEmployee(employeeId);
        return balanceRepository.findByEmployeeIdOrderByLeaveType(employeeId).stream()
                .map(b -> new LeaveBalanceResponse(b.getLeaveType(), b.getRemainingDays()))
                .toList();
    }

    private LeaveRequest getEntity(Long id) {
        return leaveRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request " + id + " not found"));
    }

    private void requirePending(LeaveRequest leave) {
        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw new BusinessRuleException("Leave request must be PENDING to change its status");
        }
    }

    private void validateDates(LocalDate startDate, LocalDate endDate) {
        if (startDate.isAfter(endDate)) {
            throw new BusinessRuleException("Start date cannot be after end date");
        }
        if (startDate.isBefore(LocalDate.now())) {
            throw new BusinessRuleException("Start date cannot be in the past");
        }
    }

    private long calculateDays(LocalDate startDate, LocalDate endDate) {
        return ChronoUnit.DAYS.between(startDate, endDate) + 1;
    }

    private LeaveResponse toResponse(LeaveRequest leave) {
        return new LeaveResponse(leave.getId(), leave.getEmployee().getId(), leave.getLeaveType(),
                leave.getStartDate(), leave.getEndDate(), calculateDays(leave.getStartDate(), leave.getEndDate()),
                leave.getReason(), leave.getStatus(), leave.getAppliedAt(), leave.getDecidedAt(), leave.getDecidedBy());
    }
}
