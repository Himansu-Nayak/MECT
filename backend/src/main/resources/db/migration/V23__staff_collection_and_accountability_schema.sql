-- ============================================================================
-- MAHAVIR TRUST - MIGRATION V23: STAFF COLLECTION, PROJECTS, QR & LEDGER
-- ============================================================================

CREATE TABLE IF NOT EXISTS staff_profiles (
    id BIGSERIAL PRIMARY KEY,
    admin_user_id BIGINT NOT NULL UNIQUE REFERENCES admin_users(id) ON DELETE RESTRICT,
    staff_code VARCHAR(30) NOT NULL UNIQUE,
    designation VARCHAR(120) NOT NULL,
    phone VARCHAR(30),
    branch_name VARCHAR(120),
    joining_date DATE,
    status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_staff_profiles_status ON staff_profiles(status);

CREATE TABLE IF NOT EXISTS collection_projects (
    id BIGSERIAL PRIMARY KEY,
    project_code VARCHAR(30) NOT NULL UNIQUE,
    name VARCHAR(160) NOT NULL,
    description TEXT,
    objective TEXT,
    funding_target NUMERIC(12,2),
    start_date DATE,
    end_date DATE,
    manager_staff_id BIGINT REFERENCES staff_profiles(id) ON DELETE SET NULL,
    programme_id BIGINT REFERENCES donation_programmes(id) ON DELETE SET NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    public_visible BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_collection_projects_status ON collection_projects(status);

CREATE TABLE IF NOT EXISTS project_assignments (
    id BIGSERIAL PRIMARY KEY,
    project_id BIGINT NOT NULL REFERENCES collection_projects(id) ON DELETE RESTRICT,
    staff_id BIGINT NOT NULL REFERENCES staff_profiles(id) ON DELETE RESTRICT,
    assigned_by VARCHAR(100) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    assigned_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_project_staff_assignment UNIQUE (project_id, staff_id)
);

CREATE TABLE IF NOT EXISTS staff_qr_identities (
    id BIGSERIAL PRIMARY KEY,
    staff_id BIGINT NOT NULL REFERENCES staff_profiles(id) ON DELETE RESTRICT,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    public_token VARCHAR(80) NOT NULL UNIQUE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    issued_by VARCHAR(100) NOT NULL,
    issued_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    revoked_at TIMESTAMP WITH TIME ZONE,
    revoked_by VARCHAR(100),
    revocation_reason VARCHAR(255)
);

CREATE INDEX IF NOT EXISTS idx_staff_qr_staff_active ON staff_qr_identities(staff_id, active);

ALTER TABLE donations ADD COLUMN IF NOT EXISTS staff_id BIGINT REFERENCES staff_profiles(id) ON DELETE SET NULL;
ALTER TABLE donations ADD COLUMN IF NOT EXISTS staff_qr_id BIGINT REFERENCES staff_qr_identities(id) ON DELETE SET NULL;
ALTER TABLE donations ADD COLUMN IF NOT EXISTS collection_project_id BIGINT REFERENCES collection_projects(id) ON DELETE SET NULL;

CREATE INDEX IF NOT EXISTS idx_donations_staff ON donations(staff_id);
CREATE INDEX IF NOT EXISTS idx_donations_collection_project ON donations(collection_project_id);

CREATE TABLE IF NOT EXISTS cash_collections (
    id BIGSERIAL PRIMARY KEY,
    collection_reference VARCHAR(40) NOT NULL UNIQUE,
    staff_id BIGINT NOT NULL REFERENCES staff_profiles(id) ON DELETE RESTRICT,
    project_id BIGINT NOT NULL REFERENCES collection_projects(id) ON DELETE RESTRICT,
    donor_name VARCHAR(160) NOT NULL,
    donor_phone VARCHAR(30),
    donor_email VARCHAR(255),
    donor_address TEXT,
    amount NUMERIC(12,2) NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    collection_date DATE NOT NULL,
    notes VARCHAR(500),
    status VARCHAR(35) NOT NULL DEFAULT 'RECORDED',
    receipt_number VARCHAR(40) UNIQUE,
    verified_by VARCHAR(100),
    verified_at TIMESTAMP WITH TIME ZONE,
    rejection_reason VARCHAR(500),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_cash_collections_staff ON cash_collections(staff_id);
CREATE INDEX IF NOT EXISTS idx_cash_collections_project ON cash_collections(project_id);
CREATE INDEX IF NOT EXISTS idx_cash_collections_status ON cash_collections(status);

CREATE TABLE IF NOT EXISTS cash_handovers (
    id BIGSERIAL PRIMARY KEY,
    handover_reference VARCHAR(40) NOT NULL UNIQUE,
    staff_id BIGINT NOT NULL REFERENCES staff_profiles(id) ON DELETE RESTRICT,
    expected_amount NUMERIC(12,2) NOT NULL,
    received_amount NUMERIC(12,2),
    discrepancy_amount NUMERIC(12,2),
    discrepancy_notes VARCHAR(500),
    status VARCHAR(35) NOT NULL DEFAULT 'DRAFT',
    submitted_at TIMESTAMP WITH TIME ZONE,
    received_by VARCHAR(100),
    received_at TIMESTAMP WITH TIME ZONE,
    resolution_notes VARCHAR(500),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_cash_handovers_staff ON cash_handovers(staff_id);
CREATE INDEX IF NOT EXISTS idx_cash_handovers_status ON cash_handovers(status);

CREATE TABLE IF NOT EXISTS cash_handover_items (
    id BIGSERIAL PRIMARY KEY,
    handover_id BIGINT NOT NULL REFERENCES cash_handovers(id) ON DELETE CASCADE,
    cash_collection_id BIGINT NOT NULL UNIQUE REFERENCES cash_collections(id) ON DELETE RESTRICT,
    amount NUMERIC(12,2) NOT NULL
);

CREATE TABLE IF NOT EXISTS project_expenses (
    id BIGSERIAL PRIMARY KEY,
    expense_reference VARCHAR(40) NOT NULL UNIQUE,
    project_id BIGINT NOT NULL REFERENCES collection_projects(id) ON DELETE RESTRICT,
    category VARCHAR(80) NOT NULL,
    description VARCHAR(500) NOT NULL,
    amount NUMERIC(12,2) NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    expense_date DATE NOT NULL,
    supporting_doc_ref VARCHAR(255),
    submitted_by VARCHAR(100) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING_APPROVAL',
    approved_by VARCHAR(100),
    approved_at TIMESTAMP WITH TIME ZONE,
    payment_reference VARCHAR(120),
    rejection_reason VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_project_expenses_project ON project_expenses(project_id);
CREATE INDEX IF NOT EXISTS idx_project_expenses_status ON project_expenses(status);

CREATE TABLE IF NOT EXISTS bank_deposits (
    id BIGSERIAL PRIMARY KEY,
    deposit_reference VARCHAR(40) NOT NULL UNIQUE,
    project_id BIGINT REFERENCES collection_projects(id) ON DELETE SET NULL,
    handover_id BIGINT REFERENCES cash_handovers(id) ON DELETE SET NULL,
    amount NUMERIC(12,2) NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    bank_account_label VARCHAR(120) NOT NULL,
    bank_reference VARCHAR(120) NOT NULL,
    deposit_date DATE NOT NULL,
    deposited_by VARCHAR(100) NOT NULL,
    reconciled BOOLEAN NOT NULL DEFAULT FALSE,
    reconciled_by VARCHAR(100),
    reconciled_at TIMESTAMP WITH TIME ZONE,
    notes VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS financial_ledger_entries (
    id BIGSERIAL PRIMARY KEY,
    entry_reference VARCHAR(50) NOT NULL UNIQUE,
    event_type VARCHAR(50) NOT NULL,
    amount NUMERIC(12,2) NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    source_account VARCHAR(80) NOT NULL,
    destination_account VARCHAR(80) NOT NULL,
    project_id BIGINT REFERENCES collection_projects(id) ON DELETE RESTRICT,
    staff_id BIGINT REFERENCES staff_profiles(id) ON DELETE RESTRICT,
    donation_id BIGINT REFERENCES donations(id) ON DELETE SET NULL,
    cash_collection_id BIGINT REFERENCES cash_collections(id) ON DELETE RESTRICT,
    expense_id BIGINT REFERENCES project_expenses(id) ON DELETE RESTRICT,
    bank_deposit_id BIGINT REFERENCES bank_deposits(id) ON DELETE RESTRICT,
    actor_username VARCHAR(100) NOT NULL,
    notes VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_ledger_project ON financial_ledger_entries(project_id);
CREATE INDEX IF NOT EXISTS idx_ledger_staff ON financial_ledger_entries(staff_id);
CREATE INDEX IF NOT EXISTS idx_ledger_event_type ON financial_ledger_entries(event_type);
