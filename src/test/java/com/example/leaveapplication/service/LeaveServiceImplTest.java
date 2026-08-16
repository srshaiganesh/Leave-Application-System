package com.example.leaveapplication.service;



import com.example.leaveapplication.dto.LeaveApplicationRequest;
import com.example.leaveapplication.entity.Employee;
import com.example.leaveapplication.entity.LeaveBalance;
import com.example.leaveapplication.entity.LeaveRequest;
import com.example.leaveapplication.entity.LeaveStatus;
import com.example.leaveapplication.entity.LeaveType;
import com.example.leaveapplication.exception.BusinessRuleException;
import com.example.leaveapplication.repository.LeaveAuditRepository;
import com.example.leaveapplication.repository.LeaveBalanceRepository;
import com.example.leaveapplication.repository.LeaveRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LeaveServiceImplTest {

    @Mock
    private EmployeeServiceImpl employeeService;

    @Mock
    private LeaveRequestRepository leaveRequestRepository;

    @Mock
    private LeaveBalanceRepository balanceRepository;

    @Mock
    private LeaveAuditRepository auditRepository;

    @InjectMocks
    private LeaveServiceImpl leaveService;

    private Employee employee;
    private LeaveBalance annualBalance;

    @BeforeEach
    void setUp() {
        employee = mock(Employee.class);

        annualBalance = new LeaveBalance(
                employee,
                LeaveType.ANNUAL,
                10
        );

        lenient()
                .when(employeeService.findEmployee(1L))
                .thenReturn(employee);
    }

    @Test
    void rejectsOverlappingApprovedOrPendingLeave() {

        LeaveApplicationRequest request =
                new LeaveApplicationRequest(
                        LeaveType.ANNUAL,
                        LocalDate.now().plusDays(2),
                        LocalDate.now().plusDays(4),
                        "Trip"
                );

        given(
                leaveRequestRepository
                        .existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                                eq(1L),
                                any(),
                                any(),
                                any()
                        )
        ).willReturn(true);

        assertThatThrownBy(
                () -> leaveService.apply(1L, request)
        )
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("overlap");

        verify(
                balanceRepository,
                never()
        ).findByEmployeeIdAndLeaveType(
                anyLong(),
                any()
        );
    }

    @Test
    void rejectsWhenRequestedDaysExceedBalance() {

        LeaveApplicationRequest request =
                new LeaveApplicationRequest(
                        LeaveType.ANNUAL,
                        LocalDate.now().plusDays(2),
                        LocalDate.now().plusDays(12),
                        "Trip"
                );

        given(
                leaveRequestRepository
                        .existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                                eq(1L),
                                any(),
                                any(),
                                any()
                        )
        ).willReturn(false);

        given(
                balanceRepository.findByEmployeeIdAndLeaveType(
                        1L,
                        LeaveType.ANNUAL
                )
        ).willReturn(Optional.of(annualBalance));

        assertThatThrownBy(
                () -> leaveService.apply(1L, request)
        )
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("only 10");

        verify(
                leaveRequestRepository,
                never()
        ).save(any());
    }

    @Test
    void rejectsPastStartDate() {

        LeaveApplicationRequest request =
                new LeaveApplicationRequest(
                        LeaveType.ANNUAL,
                        LocalDate.now().minusDays(1),
                        LocalDate.now().plusDays(2),
                        "Trip"
                );

        assertThatThrownBy(
                () -> leaveService.apply(1L, request)
        )
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("past");

        verifyNoInteractions(
                employeeService,
                leaveRequestRepository,
                balanceRepository,
                auditRepository
        );
    }

    @Test
    void rejectsStartDateAfterEndDate() {

        LeaveApplicationRequest request =
                new LeaveApplicationRequest(
                        LeaveType.ANNUAL,
                        LocalDate.now().plusDays(5),
                        LocalDate.now().plusDays(2),
                        "Trip"
                );

        assertThatThrownBy(
                () -> leaveService.apply(1L, request)
        )
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("after");

        verifyNoInteractions(
                employeeService,
                leaveRequestRepository,
                balanceRepository,
                auditRepository
        );
    }

    @Test
    void onlyPendingRequestsCanBeCancelled() {

        LeaveRequest approved = mock(LeaveRequest.class);

        given(
                leaveRequestRepository.findById(99L)
        ).willReturn(Optional.of(approved));

        given(
                approved.getStatus()
        ).willReturn(LeaveStatus.APPROVED);

        given(
                approved.getEmployee()
        ).willReturn(employee);

        // cancel() checks the employee ID before checking the status.
        given(
                employee.getId()
        ).willReturn(1L);

        assertThatThrownBy(
                () -> leaveService.cancel(99L, 1L)
        )
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("PENDING");

        verify(
                leaveRequestRepository,
                never()
        ).save(any());
    }

    @Test
    void cannotCancelAnotherEmployeesPendingRequest() {
        LeaveRequest pending = mock(LeaveRequest.class);
        Employee other = mock(Employee.class);

        given(leaveRequestRepository.findById(99L))
                .willReturn(Optional.of(pending));



        given(pending.getEmployee())
                .willReturn(other);

        assertThatThrownBy(() -> leaveService.cancel(99L, 1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("submitted");

        verify(leaveRequestRepository, never()).save(any());
    }
}

