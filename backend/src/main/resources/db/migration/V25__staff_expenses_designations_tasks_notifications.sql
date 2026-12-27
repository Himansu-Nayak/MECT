-- V25: Project Assignment, Staff Expense, Designation, Task & Notification Management

CREATE TABLE IF NOT EXISTS staff_designations (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    description VARCHAR(500),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by VARCHAR(100),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

INSERT INTO staff_designations (name, description, active, created_by)
SELECT v.name, v.description, TRUE, 'SYSTEM'
FROM (VALUES
    ('Field Coordinator', 'Coordinates grassroots field operations and project outreach'),
    ('Collection Officer', 'Handles verified cash and QR-attributed donor collections'),
    ('Project Coordinator', 'Oversees project milestones, field teams, and reporting'),
    ('Community Mobilizer', 'Engages local communities, schools, and beneficiary families'),
    ('Field Supervisor', 'Supervises field staff activities and verifies task completion'),
    ('Volunteer Coordinator', 'Manages volunteer onboarding and programme participation'),
    ('Fundraising Executive', 'Supports donor outreach and campaign fundraising'),
    ('Administrative Assistant', 'Supports trust administration and documentation'),
    ('Regional Coordinator', 'Leads multi-block trust operations across Odisha'),
    ('Finance Assistant', 'Assists with reconciliation, receipts, and expense verification')
) AS v(name, description)
WHERE NOT EXISTS (SELECT 1 FROM staff_designations d WHERE d.name = v.name);

ALTER TABLE staff_profiles ADD COLUMN IF NOT EXISTS designation_id BIGINT REFERENCES staff_designations(id) ON DELETE RESTRICT;
CREATE INDEX IF NOT EXISTS idx_staff_profiles_designation ON staff_profiles(designation_id);

CREATE TABLE IF NOT EXISTS staff_profile_audit_history (
    id BIGSERIAL PRIMARY KEY,
    staff_id BIGINT NOT NULL REFERENCES staff_profiles(id) ON DELETE RESTRICT,
    field_name VARCHAR(80) NOT NULL,
    old_value VARCHAR(500),
    new_value VARCHAR(500),
    changed_by VARCHAR(100) NOT NULL,
    reason VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_staff_audit_staff ON staff_profile_audit_history(staff_id, created_at DESC);

CREATE TABLE IF NOT EXISTS expense_categories (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(300),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

INSERT INTO expense_categories (name, description, active)
SELECT v.name, v.description, TRUE
FROM (VALUES
    ('Transportation', 'Travel, fuel, and field transit costs'),
    ('Food and refreshments', 'Meals and refreshments during field activities'),
    ('Accommodation', 'Lodging for authorized outstation field work'),
    ('Printing and stationery', 'Printed materials, forms, and office stationery'),
    ('Marketing and publicity', 'Outreach banners, pamphlets, and awareness drives'),
    ('Materials and supplies', 'Educational kits, programme supplies, and materials'),
    ('Labour and services', 'Contracted local services and field labour'),
    ('Communication', 'Mobile, internet, and courier communication costs'),
    ('Field operations', 'Direct on-site programme execution expenses'),
    ('Other approved project expenses', 'Other authorized project-specific expenses')
) AS v(name, description)
WHERE NOT EXISTS (SELECT 1 FROM expense_categories c WHERE c.name = v.name);

ALTER TABLE project_expenses ADD COLUMN IF NOT EXISTS staff_id BIGINT REFERENCES staff_profiles(id) ON DELETE RESTRICT;
ALTER TABLE project_expenses ADD COLUMN IF NOT EXISTS title VARCHAR(160);
ALTER TABLE project_expenses ADD COLUMN IF NOT EXISTS vendor_name VARCHAR(160);
ALTER TABLE project_expenses ADD COLUMN IF NOT EXISTS payment_mode VARCHAR(40);
ALTER TABLE project_expenses ADD COLUMN IF NOT EXISTS transaction_reference VARCHAR(120);
ALTER TABLE project_expenses ADD COLUMN IF NOT EXISTS notes VARCHAR(500);
ALTER TABLE project_expenses ADD COLUMN IF NOT EXISTS paid_by VARCHAR(100);
ALTER TABLE project_expenses ADD COLUMN IF NOT EXISTS paid_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE project_expenses ADD COLUMN IF NOT EXISTS clarification_notes VARCHAR(500);
CREATE INDEX IF NOT EXISTS idx_project_expenses_staff ON project_expenses(staff_id, created_at DESC);

CREATE TABLE IF NOT EXISTS expense_attachments (
    id BIGSERIAL PRIMARY KEY,
    expense_id BIGINT NOT NULL REFERENCES project_expenses(id) ON DELETE RESTRICT,
    original_filename VARCHAR(255) NOT NULL,
    stored_filename VARCHAR(255) NOT NULL UNIQUE,
    content_type VARCHAR(120) NOT NULL,
    file_size BIGINT NOT NULL,
    uploaded_by VARCHAR(100) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_expense_attachments_expense ON expense_attachments(expense_id);

CREATE TABLE IF NOT EXISTS expense_status_history (
    id BIGSERIAL PRIMARY KEY,
    expense_id BIGINT NOT NULL REFERENCES project_expenses(id) ON DELETE RESTRICT,
    from_status VARCHAR(30),
    to_status VARCHAR(30) NOT NULL,
    actor_username VARCHAR(100) NOT NULL,
    notes VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_expense_history_expense ON expense_status_history(expense_id, created_at ASC);

CREATE TABLE IF NOT EXISTS project_tasks (
    id BIGSERIAL PRIMARY KEY,
    task_reference VARCHAR(40) NOT NULL UNIQUE,
    project_id BIGINT NOT NULL REFERENCES collection_projects(id) ON DELETE RESTRICT,
    assigned_staff_id BIGINT NOT NULL REFERENCES staff_profiles(id) ON DELETE RESTRICT,
    title VARCHAR(180) NOT NULL,
    description VARCHAR(1000),
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    start_date DATE,
    due_date DATE,
    status VARCHAR(30) NOT NULL DEFAULT 'NOT_STARTED',
    assigned_by VARCHAR(100) NOT NULL,
    completion_notes VARCHAR(1000),
    evidence_doc_ref VARCHAR(255),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_project_tasks_project ON project_tasks(project_id, status);
CREATE INDEX IF NOT EXISTS idx_project_tasks_staff ON project_tasks(assigned_staff_id, status);

CREATE TABLE IF NOT EXISTS task_activity_history (
    id BIGSERIAL PRIMARY KEY,
    task_id BIGINT NOT NULL REFERENCES project_tasks(id) ON DELETE RESTRICT,
    from_status VARCHAR(30),
    to_status VARCHAR(30) NOT NULL,
    actor_username VARCHAR(100) NOT NULL,
    notes VARCHAR(1000),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_task_history_task ON task_activity_history(task_id, created_at ASC);

CREATE TABLE IF NOT EXISTS workforce_notifications (
    id BIGSERIAL PRIMARY KEY,
    recipient_username VARCHAR(100) NOT NULL,
    recipient_role VARCHAR(40),
    event_type VARCHAR(60) NOT NULL,
    title VARCHAR(180) NOT NULL,
    message VARCHAR(600) NOT NULL,
    resource_type VARCHAR(60),
    resource_ref VARCHAR(80),
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_workforce_notif_user ON workforce_notifications(recipient_username, is_read, created_at DESC);
