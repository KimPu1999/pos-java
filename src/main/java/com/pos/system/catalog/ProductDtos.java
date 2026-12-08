package com.pos.system.catalog;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class ProductDtos {
    private ProductDtos() {}
    public record CategoryRequest(@NotBlank @Size(max=60) String code,@NotBlank @Size(max=200) String name,String localizedName,UUID parentId) {}
    public record BrandRequest(@NotBlank @Size(max=60) String code,@NotBlank @Size(max=200) String name,String description) {}
    public record UnitRequest(@NotBlank @Size(max=30) String code,@NotBlank @Size(max=80) String name,@NotBlank String dimension,@Min(0) @Max(6) Integer precisionScale) {}
    public record ProductRequest(@NotBlank @Size(max=60) String productCode,@NotBlank @Size(max=240) String name,String localizedName,@NotBlank String productType,UUID brandId,UUID categoryId,UUID baseUnitId,@NotBlank @Size(max=100) String sku,BigDecimal defaultPrice) {}
    public record BarcodeRequest(@NotBlank @Size(max=120) String barcode,@NotBlank String barcodeType,Boolean primary) {}
    public record PriceRequest(@NotNull UUID priceListId,@NotNull @DecimalMin("0") BigDecimal price,@DecimalMin("0.000001") BigDecimal minimumQuantity) {}
    public record StatusRequest(@NotBlank @Size(max=500) String reason) {}
    public record CategoryResponse(UUID id,String code,String name,String localizedName,UUID parentId,String status) {}
    public record BrandResponse(UUID id,String code,String name,String status) {}
    public record UnitResponse(UUID id,String code,String name,String dimension) {}
    public record ProductResponse(UUID id,UUID businessId,String productCode,String name,String localizedName,String productType,String status,UUID brandId,UUID categoryId,Instant createdAt) {}
    public record VariantResponse(UUID id,UUID productId,String variantCode,String name,String sku,UUID baseUnitId,BigDecimal defaultPrice,String status,boolean isDefault) {}
}
