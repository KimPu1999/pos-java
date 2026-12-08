package com.pos.system.common.tenant;

import java.util.UUID;

public final class TenantContextHolder {
    private static final ThreadLocal<UUID> CURRENT = new ThreadLocal<>();
    private TenantContextHolder() {}
    public static void set(UUID tenantId){CURRENT.set(tenantId);}
    public static UUID get(){return CURRENT.get();}
    public static UUID require(){UUID id=get();if(id==null)throw new IllegalStateException("Tenant context is required");return id;}
    public static void clear(){CURRENT.remove();}
}
