package com.pos.system.procurement;
import jakarta.validation.Valid; import jakarta.validation.constraints.*; import java.math.BigDecimal; import java.time.Instant; import java.time.LocalDate; import java.util.*;
public final class ProcurementDtos { private ProcurementDtos(){}
 public record SupplierRequest(@NotBlank @Size(max=240) String displayName,String legalName,@NotBlank String supplierType,String countryCode,@Pattern(regexp="^[A-Za-z]{3}$") String currency,String email,String phone){}
 public record SupplierResponse(UUID id,UUID businessId,String supplierCode,String displayName,String legalName,String supplierType,String status,String countryCode,String currency,Instant createdAt){}
 public record PurchaseItem(@NotNull UUID variantId,@NotNull UUID purchaseUnitId,@NotNull @DecimalMin("0.000001") BigDecimal quantity,@NotNull @DecimalMin("0") BigDecimal baseQuantity,@NotNull @DecimalMin("0") BigDecimal unitPrice,@DecimalMin("0") BigDecimal discountAmount,@DecimalMin("0") BigDecimal taxAmount,LocalDate expectedDeliveryDate){}
 public record PurchaseOrderRequest(@NotNull UUID supplierId,UUID branchId,@NotNull UUID receivingWarehouseId,@NotBlank @Pattern(regexp="^[A-Za-z]{3}$") String currency,String paymentTerms,@NotEmpty List<@Valid PurchaseItem> items,String notes){}
 public record PurchaseOrderResponse(UUID id,UUID businessId,String number,UUID supplierId,String status,BigDecimal subtotal,BigDecimal total,Instant createdAt){}
 public record StatusRequest(@NotBlank @Size(max=500) String reason){}
}
