CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(320) NOT NULL,
    normalized_email VARCHAR(320) NOT NULL,
    phone VARCHAR(30),
    password_hash VARCHAR(255) NOT NULL,
    status VARCHAR(32) NOT NULL,
    email_verified_at TIMESTAMPTZ,
    last_login_at TIMESTAMPTZ,
    password_changed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    failed_login_attempts INTEGER NOT NULL DEFAULT 0,
    locked_until TIMESTAMPTZ,
    mfa_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    security_version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uq_users_normalized_email UNIQUE (normalized_email),
    CONSTRAINT ck_users_status CHECK (status IN ('PENDING_VERIFICATION','ACTIVE','SUSPENDED','LOCKED','DISABLED','ARCHIVED'))
);
CREATE INDEX idx_users_status ON users(status);

CREATE TABLE roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(), name VARCHAR(80) NOT NULL UNIQUE,
    scope VARCHAR(20) NOT NULL, system_defined BOOLEAN NOT NULL DEFAULT TRUE, active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_roles_scope CHECK (scope IN ('PLATFORM','BUSINESS','OTHER'))
);
CREATE TABLE permissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(), name VARCHAR(120) NOT NULL UNIQUE, description VARCHAR(255), active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE role_permissions (role_id UUID NOT NULL REFERENCES roles(id), permission_id UUID NOT NULL REFERENCES permissions(id), PRIMARY KEY(role_id, permission_id));
CREATE TABLE user_roles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(), user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE, role_id UUID NOT NULL REFERENCES roles(id), tenant_id UUID REFERENCES tenants(id), branch_id UUID,
    active BOOLEAN NOT NULL DEFAULT TRUE, created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE UNIQUE INDEX uq_user_roles_scope ON user_roles(user_id, role_id, tenant_id, branch_id) NULLS NOT DISTINCT;
CREATE INDEX idx_user_roles_tenant ON user_roles(tenant_id, user_id);

CREATE TABLE user_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(), user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    device_label VARCHAR(120), client_type VARCHAR(20) NOT NULL, ip_address INET, user_agent VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP, last_activity_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMPTZ NOT NULL, revoked_at TIMESTAMPTZ, security_version BIGINT NOT NULL,
    CONSTRAINT ck_session_client_type CHECK (client_type IN ('BROWSER','MOBILE','OTHER'))
);
CREATE INDEX idx_sessions_user_active ON user_sessions(user_id, revoked_at, expires_at);

CREATE TABLE refresh_tokens (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(), session_id UUID NOT NULL REFERENCES user_sessions(id) ON DELETE CASCADE,
    token_hash VARCHAR(128) NOT NULL UNIQUE, family_id UUID NOT NULL, issued_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMPTZ NOT NULL, consumed_at TIMESTAMPTZ, revoked_at TIMESTAMPTZ, replaced_by UUID REFERENCES refresh_tokens(id)
);
CREATE INDEX idx_refresh_family ON refresh_tokens(family_id);

CREATE TABLE password_reset_tokens (id UUID PRIMARY KEY DEFAULT gen_random_uuid(), user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE, token_hash VARCHAR(128) NOT NULL UNIQUE, expires_at TIMESTAMPTZ NOT NULL, consumed_at TIMESTAMPTZ, created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP);
CREATE TABLE email_verification_tokens (id UUID PRIMARY KEY DEFAULT gen_random_uuid(), user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE, token_hash VARCHAR(128) NOT NULL UNIQUE, expires_at TIMESTAMPTZ NOT NULL, consumed_at TIMESTAMPTZ, created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP);
CREATE INDEX idx_password_reset_user ON password_reset_tokens(user_id, expires_at);
CREATE INDEX idx_email_verify_user ON email_verification_tokens(user_id, expires_at);

CREATE TABLE login_attempts (id UUID PRIMARY KEY DEFAULT gen_random_uuid(), normalized_email VARCHAR(320), ip_address INET, succeeded BOOLEAN NOT NULL, created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP);
CREATE INDEX idx_login_attempts_email_time ON login_attempts(normalized_email, created_at);
CREATE TABLE mfa_credentials (user_id UUID PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE, encrypted_secret TEXT NOT NULL, enabled_at TIMESTAMPTZ, updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP);
CREATE TABLE mfa_recovery_codes (id UUID PRIMARY KEY DEFAULT gen_random_uuid(), user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE, code_hash VARCHAR(128) NOT NULL, used_at TIMESTAMPTZ, created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP);
CREATE TABLE security_events (id UUID PRIMARY KEY DEFAULT gen_random_uuid(), actor_id UUID REFERENCES users(id), target_user_id UUID REFERENCES users(id), tenant_id UUID REFERENCES tenants(id), event_type VARCHAR(80) NOT NULL, result VARCHAR(20) NOT NULL, request_id VARCHAR(100), client_ip INET, metadata JSONB NOT NULL DEFAULT '{}'::jsonb, created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP);
CREATE INDEX idx_security_events_time ON security_events(created_at); CREATE INDEX idx_security_events_target ON security_events(target_user_id, created_at);
CREATE TABLE audit_logs (id UUID PRIMARY KEY DEFAULT gen_random_uuid(), actor_id UUID REFERENCES users(id), action VARCHAR(120) NOT NULL, entity_type VARCHAR(80), entity_id UUID, request_id VARCHAR(100), metadata JSONB NOT NULL DEFAULT '{}'::jsonb, created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP);

INSERT INTO roles(name, scope, system_defined) VALUES
('PLATFORM_SUPER_ADMIN','PLATFORM',TRUE),('PLATFORM_ADMIN','PLATFORM',TRUE),('PLATFORM_SUPPORT','PLATFORM',TRUE),('PLATFORM_AUDITOR','PLATFORM',TRUE),
('BUSINESS_OWNER','BUSINESS',TRUE),('BUSINESS_ADMIN','BUSINESS',TRUE),('BRANCH_MANAGER','BUSINESS',TRUE),('STORE_MANAGER','BUSINESS',TRUE),('CASHIER','BUSINESS',TRUE),('INVENTORY_MANAGER','BUSINESS',TRUE),('PURCHASE_MANAGER','BUSINESS',TRUE),('ACCOUNTANT','BUSINESS',TRUE),('SALES_MANAGER','BUSINESS',TRUE),('AUDITOR','BUSINESS',TRUE),('CUSTOMER','OTHER',TRUE)
ON CONFLICT (name) DO NOTHING;
INSERT INTO permissions(name, description) VALUES
('platform.read','Read platform data'),('platform.manage','Manage platform data'),('user.read','Read users'),('user.create','Create users'),('user.update','Update users'),('user.disable','Disable users'),('role.read','Read roles'),('role.assign','Assign roles'),('business.read','Read businesses'),('business.manage','Manage businesses'),('branch.read','Read branches'),('branch.manage','Manage branches'),('product.read','Read products'),('product.create','Create products'),('product.update','Update products'),('product.archive','Archive products'),('inventory.read','Read inventory'),('inventory.adjust','Adjust inventory'),('inventory.transfer','Transfer inventory'),('purchase.read','Read purchases'),('purchase.create','Create purchases'),('purchase.approve','Approve purchases'),('pos.access','Access POS'),('shift.open','Open shifts'),('shift.close','Close shifts'),('sale.create','Create sales'),('sale.read','Read sales'),('sale.void','Void sales'),('refund.create','Create refunds'),('refund.approve','Approve refunds'),('report.read','Read reports'),('finance.read','Read finance'),('finance.manage','Manage finance'),('audit.read','Read audit logs')
ON CONFLICT (name) DO NOTHING;
