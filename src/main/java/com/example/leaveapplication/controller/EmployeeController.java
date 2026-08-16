package com.example.leaveapplication.controller;

import com.example.leaveapplication.dto.EmployeeRequest;
import com.example.leaveapplication.dto.EmployeeResponse;
import com.example.leaveapplication.dto.LeaveBalanceResponse;
import com.example.leaveapplication.service.EmployeeServiceImpl;
import com.example.leaveapplication.service.LeaveServiceImpl;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {
    private final EmployeeServiceImpl employeeService;
    private final LeaveServiceImpl leaveService;

    public EmployeeController(EmployeeServiceImpl employeeService, LeaveServiceImpl leaveService) {
        this.employeeService = employeeService;
        this.leaveService = leaveService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeResponse create(@Valid @RequestBody EmployeeRequest request) {
        return employeeService.create(request);
    }

    @GetMapping
    public List<EmployeeResponse> getAll() { return employeeService.getAll(); }

    @GetMapping("/{id}")
    public EmployeeResponse get(@PathVariable Long id) { return employeeService.get(id); }

    @PutMapping("/{id}")
    public EmployeeResponse update(@PathVariable Long id, @Valid @RequestBody EmployeeRequest request) {
        return employeeService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) { employeeService.delete(id); }

    @GetMapping("/{id}/leave-balance")
    public List<LeaveBalanceResponse> balances(@PathVariable Long id) { return leaveService.balances(id); }
}
