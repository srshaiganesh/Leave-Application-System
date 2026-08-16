package com.example.leaveapplication.service;

import com.example.leaveapplication.dto.EmployeeRequest;
import com.example.leaveapplication.dto.EmployeeResponse;
import com.example.leaveapplication.entity.Employee;
import com.example.leaveapplication.entity.LeaveBalance;
import com.example.leaveapplication.entity.LeaveType;
import com.example.leaveapplication.exception.BusinessRuleException;
import com.example.leaveapplication.exception.ResourceNotFoundException;
import com.example.leaveapplication.repository.EmployeeRepository;
import com.example.leaveapplication.repository.LeaveBalanceRepository;
import com.example.leaveapplication.repository.LeaveRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;


@Service
public class EmployeeServiceImpl implements EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final LeaveBalanceRepository balanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;

    public EmployeeServiceImpl(EmployeeRepository employeeRepository, LeaveBalanceRepository balanceRepository, LeaveRequestRepository leaveRequestRepository) {
        this.employeeRepository = employeeRepository;
        this.balanceRepository = balanceRepository;
        this.leaveRequestRepository = leaveRequestRepository;
    }

    @Transactional
    public EmployeeResponse create(EmployeeRequest request) {
        if (employeeRepository.existsByEmailIgnoreCase(request.email())) {
            throw new BusinessRuleException("An employee with email " + request.email() + " already exists");
        }
        Employee employee = employeeRepository.save(new Employee(request.name(), request.email()));
        balanceRepository.saveAll(List.of(
                new LeaveBalance(employee, LeaveType.ANNUAL, 20),
                new LeaveBalance(employee, LeaveType.SICK, 10),
                new LeaveBalance(employee, LeaveType.CASUAL, 7)
        ));
        return toResponse(employee);
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponse> getAll() {
        return employeeRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public EmployeeResponse get(Long id) {
        return toResponse(findEmployee(id));
    }

    @Transactional
    public EmployeeResponse update(Long id, EmployeeRequest request) {
        Employee employee = findEmployee(id);
        if (!employee.getEmail().equalsIgnoreCase(request.email()) && employeeRepository.existsByEmailIgnoreCase(request.email())) {
            throw new BusinessRuleException("An employee with email " + request.email() + " already exists");
        }
        employee.setName(request.name());
        employee.setEmail(request.email());
        return toResponse(employeeRepository.save(employee));
    }

    @Transactional
    public void delete(Long id) {
        Employee employee = findEmployee(id);
        if (leaveRequestRepository.existsByEmployeeId(id)) {
            throw new BusinessRuleException("Cannot delete employee " + id + " because leave history exists");
        }
        balanceRepository.deleteAll(balanceRepository.findByEmployeeIdOrderByLeaveType(id));
        employeeRepository.delete(employee);
    }

    public Employee findEmployee(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee " + id + " not found"));
    }

    private EmployeeResponse toResponse(Employee employee) {
        return new EmployeeResponse(employee.getId(), employee.getName(), employee.getEmail());
    }
}
