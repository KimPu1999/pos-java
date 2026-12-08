package com.pos.system.common.tenant;

import java.util.UUID;

/** Request-scoped tenant boundary for future authenticated business APIs. */
public final class TenantContext {
    private static final ThreadLocal<UUID> CURRENT = new ThreadLocal<>();
    private TenantContext() {}
    public static void set(UUID tenantId) { CURRENT.set(tenantId); }
    public static UUID getRequired() { UUID id = CURRENT.get(); if (id == null) throw new IllegalStateException("Tenant context is not established"); return id; }
    public static void clear() { CURRENT.remove(); }
}
