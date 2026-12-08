package com.pos.system.location;

import com.pos.system.common.api.ApiResponse;
import com.pos.system.common.api.RequestIdFilter;
import jakarta.validation.Valid;
import org.slf4j.MDC;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1")
public class LocationController {
    private final LocationService service;
    public LocationController(LocationService service){this.service=service;}
    private String rid(){return MDC.get(RequestIdFilter.MDC_KEY);}
    private UUID user(Jwt j){return UUID.fromString(j.getSubject());}
    private UUID tenant(Jwt j){return UUID.fromString(j.getClaimAsString("tenant_id"));}
    @PreAuthorize("isAuthenticated") @PostMapping("/branches") public ApiResponse<LocationDtos.LocationResponse> branch(@AuthenticationPrincipal Jwt j,@Valid @RequestBody LocationDtos.CreateBranchRequest r){return ApiResponse.of(service.createBranch(user(j),tenant(j),r),rid());}
    @PreAuthorize("isAuthenticated") @GetMapping("/branches") public ApiResponse<List<LocationDtos.LocationResponse>> branches(@AuthenticationPrincipal Jwt j){return ApiResponse.of(service.branches(user(j),tenant(j)),rid());}
    @PreAuthorize("isAuthenticated") @PostMapping("/stores") public ApiResponse<LocationDtos.LocationResponse> store(@AuthenticationPrincipal Jwt j,@Valid @RequestBody LocationDtos.CreateStoreRequest r){return ApiResponse.of(service.createStore(user(j),tenant(j),r),rid());}
    @PreAuthorize("isAuthenticated") @GetMapping("/stores") public ApiResponse<List<LocationDtos.LocationResponse>> stores(@AuthenticationPrincipal Jwt j,@RequestParam(required=false) UUID branchId){return ApiResponse.of(service.stores(user(j),tenant(j),branchId),rid());}
    @PreAuthorize("isAuthenticated") @PostMapping("/warehouses") public ApiResponse<LocationDtos.LocationResponse> warehouse(@AuthenticationPrincipal Jwt j,@Valid @RequestBody LocationDtos.CreateWarehouseRequest r){return ApiResponse.of(service.createWarehouse(user(j),tenant(j),r),rid());}
    @PreAuthorize("isAuthenticated") @GetMapping("/warehouses") public ApiResponse<List<LocationDtos.LocationResponse>> warehouses(@AuthenticationPrincipal Jwt j,@RequestParam(required=false) UUID branchId){return ApiResponse.of(service.warehouses(user(j),tenant(j),branchId),rid());}
    @PreAuthorize("isAuthenticated") @PostMapping("/{type}/{id}/status") public ApiResponse<com.pos.system.auth.AuthDtos.MessageResponse> status(@AuthenticationPrincipal Jwt j,@PathVariable String type,@PathVariable UUID id,@RequestParam String value,@Valid @RequestBody LocationDtos.StatusRequest r){service.changeStatus(user(j),tenant(j),type,id,value.toUpperCase(Locale.ROOT),r.reason());return ApiResponse.of(new com.pos.system.auth.AuthDtos.MessageResponse("Location status updated."),rid());}
}
