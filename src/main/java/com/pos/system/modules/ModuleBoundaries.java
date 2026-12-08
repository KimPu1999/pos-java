package com.pos.system.modules;

/** Package boundary marker for the modular monolith's feature areas. */
public final class ModuleBoundaries {
    private ModuleBoundaries() {}
    public static final String[] FEATURES = {"authentication", "users", "businesses", "branches", "products", "inventory", "sales", "payments", "reports", "accounting"};
}
