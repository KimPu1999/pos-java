package com.pos.system.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import com.pos.system.common.api.ApiResponse;
import org.slf4j.MDC;
import com.pos.system.common.api.RequestIdFilter;

@RestController @RequestMapping("/api/v1/rbac") @PreAuthorize("hasAuthority('role.read')")
public class RoleController {
    private final RoleService roles; public RoleController(RoleService roles){this.roles=roles;} private String rid(){return MDC.get(RequestIdFilter.MDC_KEY);}
    public record RoleAssignment(@NotBlank String roleName, UUID tenantId, UUID branchId){}
    @GetMapping("/roles") public ApiResponse<List<Map<String,Object>>> roles(){return ApiResponse.of(roles.listRoles(),rid());}
    @GetMapping("/permissions") public ApiResponse<List<Map<String,Object>>> permissions(){return ApiResponse.of(roles.listPermissions(),rid());}
    @PreAuthorize("hasAuthority('role.assign')") @PostMapping("/users/{userId}/roles") public ApiResponse<AuthDtos.MessageResponse> assign(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID userId,@Valid @RequestBody RoleAssignment r){roles.assign(UUID.fromString(jwt.getSubject()),userId,r.roleName(),r.tenantId(),r.branchId());return ApiResponse.of(new AuthDtos.MessageResponse("Role assigned."),rid());}
    @PreAuthorize("hasAuthority('role.assign')") @DeleteMapping("/users/{userId}/roles") public ApiResponse<AuthDtos.MessageResponse> remove(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID userId,@RequestParam String roleName,@RequestParam(required=false) UUID tenantId,@RequestParam(required=false) UUID branchId){roles.remove(UUID.fromString(jwt.getSubject()),userId,roleName,tenantId,branchId);return ApiResponse.of(new AuthDtos.MessageResponse("Role removed."),rid());}
}
