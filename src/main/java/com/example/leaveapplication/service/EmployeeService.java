package com.example.leaveapplication.service;

import com.example.leaveapplication.dto.EmployeeRequest;
import com.example.leaveapplication.dto.EmployeeResponse;
import com.example.leaveapplication.entity.Employee;

import java.util.List;

public interface EmployeeService {
    public EmployeeResponse create(EmployeeRequest request);
    public List<EmployeeResponse> getAll();
    public EmployeeResponse get(Long id);
    public EmployeeResponse update(Long id, EmployeeRequest request);
    public void delete(Long id);
    public Employee findEmployee(Long id);

}
