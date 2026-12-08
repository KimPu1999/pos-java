package com.pos.system.location;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class LocationDtos {
    private LocationDtos() {}
    public record CreateBranchRequest(@NotBlank @Size(max=40) String code, @NotBlank @Size(max=200) String name,
                                      @NotBlank String branchType, String timezone, Boolean headOffice) {}
    public record CreateStoreRequest(@NotNull UUID branchId, @NotBlank @Size(max=40) String code,
                                     @NotBlank @Size(max=200) String name, @NotBlank String storeType) {}
    public record CreateWarehouseRequest(UUID branchId, @NotBlank @Size(max=40) String code,
                                        @NotBlank @Size(max=200) String name, @NotBlank String warehouseType,
                                        @NotBlank String ownershipScope) {}
    public record StatusRequest(@NotBlank @Size(max=500) String reason) {}
    public record LocationResponse(UUID id, UUID businessId, UUID branchId, String code, String name,
                                   String type, String status, boolean defaultLocation, boolean headOffice,
                                   Instant createdAt) {}
    public record HierarchyResponse(LocationResponse location, long childCount) {}
}
