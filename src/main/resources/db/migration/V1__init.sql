-- V1__init.sql: Initial schema for DocGen SaaS

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE tenants (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(255) NOT NULL,
    api_key     VARCHAR(512) NOT NULL UNIQUE,
    active      BOOLEAN NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE templates (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id       UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name            VARCHAR(255) NOT NULL,
    engine_type     VARCHAR(10) NOT NULL CHECK (engine_type IN ('HTML', 'DOCX')),
    s3_key          VARCHAR(512) NOT NULL,
    sample_payload  JSONB,
    created_at      TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_templates_tenant_id ON templates(tenant_id);

-- Seed a default test tenant for local development
INSERT INTO tenants (id, name, api_key)
VALUES (
    '00000000-0000-0000-0000-000000000001',
    'Test Tenant',
    'test-api-key-local-dev-12345'
);
