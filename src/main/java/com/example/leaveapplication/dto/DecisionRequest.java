package com.example.leaveapplication.dto;

import jakarta.validation.constraints.NotNull;

public record DecisionRequest(@NotNull(message = "Manager ID is required") Long managerId) {}
