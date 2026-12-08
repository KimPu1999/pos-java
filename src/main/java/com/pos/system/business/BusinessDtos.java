package com.pos.system.business;
import jakarta.validation.constraints.*; import java.time.Instant; import java.util.UUID;
public final class BusinessDtos { private BusinessDtos(){}
 public record ApplicationRequest(@NotBlank @Size(max=200) String businessName,@Size(max=200) String legalName,@NotBlank @Size(max=60) String businessType,@Email @NotBlank String email,@Pattern(regexp="^\\+?[0-9 ()-]{7,30}$") String phone,@NotBlank @Pattern(regexp="^[A-Za-z]{2}$") String countryCode,String stateRegion,String city,String township,String addressLine,String postalCode,String registrationNumber,String taxIdentificationNumber,@Pattern(regexp="^[A-Za-z]{3}$") String defaultCurrency,String timezone,String defaultLanguage){}
 public record ApplicationResponse(UUID id,UUID applicantId,String businessName,String legalName,String email,String countryCode,String status,String reviewNotes,Instant createdAt,Instant updatedAt){}
 public record BusinessResponse(UUID id,String businessCode,String slug,String displayName,String legalName,String status,String countryCode,String timezone,String defaultCurrency,String defaultLanguage,Instant activatedAt,Instant suspendedAt,Instant archivedAt){}
 public record StatusRequest(@NotBlank @Size(max=500) String reason){}
 public record TenantSwitchRequest(@NotNull UUID businessId){}
}
