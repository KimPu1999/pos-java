package com.pos.system.workforce;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class WorkforceDtos {
    private WorkforceDtos() {}
    public record EmployeeRequest(UUID membershipId, @NotBlank @Size(max=100) String firstName, @NotBlank @Size(max=100) String lastName, String workEmail, String phone, UUID departmentId, UUID jobPositionId, UUID reportingManagerEmployeeId, @NotBlank String employmentType, LocalDate hireDate) {}
    public record StatusRequest(@NotBlank @Size(max=500) String reason) {}
    public record EmployeeResponse(UUID id, UUID businessId, UUID membershipId, String employeeCode, String firstName, String lastName, String displayName, String employmentType, String employmentStatus, UUID departmentId, UUID jobPositionId, LocalDate hireDate, Instant createdAt) {}
    public record DepartmentRequest(@NotBlank @Size(max=40) String code, @NotBlank @Size(max=160) String name, UUID parentDepartmentId) {}
    public record DepartmentResponse(UUID id, String code, String name, UUID parentDepartmentId, String status) {}
    public record PositionRequest(@NotBlank @Size(max=40) String code, @NotBlank @Size(max=160) String title, UUID departmentId, String positionLevel) {}
    public record PositionResponse(UUID id, String code, String title, UUID departmentId, String status) {}
    public record CustomRoleRequest(@NotBlank @Size(max=60) String code, @NotBlank @Size(max=120) String name, String description, String allowedScopeTypes) {}
}
