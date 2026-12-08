package com.pos.system.workforce;

import com.pos.system.common.api.ApiResponse;
import com.pos.system.common.api.RequestIdFilter;
import jakarta.validation.Valid;
import org.slf4j.MDC;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController @RequestMapping("/api/v1/workforce") @PreAuthorize("isAuthenticated")
public class WorkforceController {
    private final WorkforceService service; public WorkforceController(WorkforceService service){this.service=service;}
    private String rid(){return MDC.get(RequestIdFilter.MDC_KEY);} private UUID u(Jwt j){return UUID.fromString(j.getSubject());} private UUID b(Jwt j){return UUID.fromString(j.getClaimAsString("tenant_id"));}
    @PostMapping("/employees") public ApiResponse<WorkforceDtos.EmployeeResponse> employee(@AuthenticationPrincipal Jwt j,@Valid @RequestBody WorkforceDtos.EmployeeRequest r){return ApiResponse.of(service.createEmployee(u(j),b(j),r),rid());}
    @GetMapping("/employees") public ApiResponse<List<WorkforceDtos.EmployeeResponse>> employees(@AuthenticationPrincipal Jwt j,@RequestParam(required=false) String status){return ApiResponse.of(service.employees(u(j),b(j),status),rid());}
    @PostMapping("/employees/{id}/status") public ApiResponse<com.pos.system.auth.AuthDtos.MessageResponse> status(@AuthenticationPrincipal Jwt j,@PathVariable UUID id,@RequestParam String value,@Valid @RequestBody WorkforceDtos.StatusRequest r){service.changeStatus(u(j),b(j),id,value.toUpperCase(Locale.ROOT),r.reason());return ApiResponse.of(new com.pos.system.auth.AuthDtos.MessageResponse("Employee status updated."),rid());}
    @PostMapping("/departments") public ApiResponse<WorkforceDtos.DepartmentResponse> department(@AuthenticationPrincipal Jwt j,@Valid @RequestBody WorkforceDtos.DepartmentRequest r){return ApiResponse.of(service.createDepartment(u(j),b(j),r),rid());}
    @GetMapping("/departments") public ApiResponse<List<WorkforceDtos.DepartmentResponse>> departments(@AuthenticationPrincipal Jwt j){return ApiResponse.of(service.departments(u(j),b(j)),rid());}
    @PostMapping("/positions") public ApiResponse<WorkforceDtos.PositionResponse> position(@AuthenticationPrincipal Jwt j,@Valid @RequestBody WorkforceDtos.PositionRequest r){return ApiResponse.of(service.createPosition(u(j),b(j),r),rid());}
    @GetMapping("/positions") public ApiResponse<List<WorkforceDtos.PositionResponse>> positions(@AuthenticationPrincipal Jwt j){return ApiResponse.of(service.positions(u(j),b(j)),rid());}
    @PostMapping("/roles") public ApiResponse<com.pos.system.auth.AuthDtos.MessageResponse> role(@AuthenticationPrincipal Jwt j,@Valid @RequestBody WorkforceDtos.CustomRoleRequest r){service.createCustomRole(u(j),b(j),r);return ApiResponse.of(new com.pos.system.auth.AuthDtos.MessageResponse("Custom role created."),rid());}
    @GetMapping("/roles") public ApiResponse<List<Map<String,Object>>> roles(@AuthenticationPrincipal Jwt j){return ApiResponse.of(service.customRoles(u(j),b(j)),rid());}
}
