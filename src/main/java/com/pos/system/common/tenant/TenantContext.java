package com.pos.system.common.tenant;

import java.util.UUID;

/** Request-scoped tenant boundary for future authenticated business APIs. */
public final class TenantContext {
    private TenantContext() {}
    public static void set(UUID tenantId) { TenantContextHolder.set(tenantId); }
    public static UUID getRequired() { return TenantContextHolder.require(); }
    public static void clear() { TenantContextHolder.clear(); }
}
