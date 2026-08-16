package com.example.leaveapplication.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "leave_audits")
public class LeaveAudit {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "leave_request_id", nullable = false)
    private LeaveRequest leaveRequest;

    @Column(nullable = false)
    private Long changedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LeaveStatus statusTo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AuditAction action;

    @Column(nullable = false)
    private Instant changedAt;

    public LeaveAudit() {}

    public LeaveAudit(LeaveRequest leaveRequest, Long changedBy, LeaveStatus statusTo,
                      AuditAction action, Instant changedAt) {
        this.leaveRequest = leaveRequest;
        this.changedBy = changedBy;
        this.statusTo = statusTo;
        this.action = action;
        this.changedAt = changedAt;
    }

    public Long getId() { return id; }
    public LeaveRequest getLeaveRequest() { return leaveRequest; }
    public Long getChangedBy() { return changedBy; }
    public LeaveStatus getStatusTo() { return statusTo; }
    public AuditAction getAction() { return action; }
    public Instant getChangedAt() { return changedAt; }
}
