-- Multi-Tenant CRM Database Initialization Script for VertexCRM
-- This script creates the database, user, and initializes the schema
-- Updated: December 2025

-- ============================================
-- 1. CREATE DATABASE AND USER
-- ============================================

-- Create new database (vertexcrm as per application.yml)
CREATE DATABASE vertexcrm;

-- Create user with password (or use existing postgres user)
-- Uncomment to create new user:
-- CREATE USER crm_user WITH PASSWORD 'crm_password';

-- ============================================
-- 2. CONNECT TO DATABASE
-- ============================================

\c vertexcrm;

-- ============================================
-- 3. GRANT PRIVILEGES
-- ============================================

GRANT ALL ON SCHEMA public TO postgres;
GRANT ALL PRIVILEGES ON ALL TABLES IN SCHEMA public TO postgres;
GRANT ALL PRIVILEGES ON ALL SEQUENCES IN SCHEMA public TO postgres;

-- ============================================
-- 4. CREATE SEQUENCES (for ID generation)
-- ============================================

CREATE SEQUENCE IF NOT EXISTS organization_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE IF NOT EXISTS role_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE IF NOT EXISTS member_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE IF NOT EXISTS lead_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE IF NOT EXISTS contact_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE IF NOT EXISTS account_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE IF NOT EXISTS deal_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE IF NOT EXISTS activity_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE IF NOT EXISTS workflow_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE IF NOT EXISTS ticket_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE IF NOT EXISTS notification_seq START WITH 1 INCREMENT BY 50;
CREATE SEQUENCE IF NOT EXISTS role_access_seq START WITH 1 INCREMENT BY 50;

-- ============================================
-- 5. CREATE TABLES
-- Note: Tables will be auto-created by Hibernate (ddl-auto: update)
-- This section is for reference and schema documentation
-- ============================================

-- Organization Table
CREATE TABLE IF NOT EXISTS organization (
    org_id BIGINT PRIMARY KEY,
    org_email VARCHAR(255) UNIQUE,
    org_name VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Role Table
CREATE TABLE IF NOT EXISTS role (
    role_id BIGINT PRIMARY KEY,
    role_name VARCHAR(100) UNIQUE NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Member (User) Table
CREATE TABLE IF NOT EXISTS member (
    member_id BIGINT PRIMARY KEY,
    email VARCHAR(255) NOT NULL,
    name VARCHAR(255),
    password VARCHAR(255) NOT NULL,
    org_id BIGINT NOT NULL REFERENCES organization(org_id) ON DELETE CASCADE,
    role_id BIGINT REFERENCES role(role_id),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(email, org_id)
);

-- Lead Table
CREATE TABLE IF NOT EXISTS lead (
    lead_id BIGINT PRIMARY KEY,
    first_name VARCHAR(255),
    last_name VARCHAR(255),
    email VARCHAR(255),
    phone VARCHAR(20),
    company VARCHAR(255),
    status VARCHAR(100),
    source VARCHAR(100),
    org_id BIGINT NOT NULL REFERENCES organization(org_id) ON DELETE CASCADE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Contact Table
CREATE TABLE IF NOT EXISTS contact (
    contact_id BIGINT PRIMARY KEY,
    first_name VARCHAR(255),
    last_name VARCHAR(255),
    email VARCHAR(255),
    phone VARCHAR(20),
    address VARCHAR(255),
    org_id BIGINT NOT NULL REFERENCES organization(org_id) ON DELETE CASCADE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Account Table
CREATE TABLE IF NOT EXISTS account (
    account_id BIGINT PRIMARY KEY,
    account_name VARCHAR(255) NOT NULL,
    email VARCHAR(255),
    phone VARCHAR(20),
    website VARCHAR(255),
    industry VARCHAR(100),
    org_id BIGINT NOT NULL REFERENCES organization(org_id) ON DELETE CASCADE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Deal Table
CREATE TABLE IF NOT EXISTS deal (
    deal_id BIGINT PRIMARY KEY,
    deal_name VARCHAR(255) NOT NULL,
    stage VARCHAR(100),
    amount DECIMAL(19, 2),
    probability DECIMAL(5, 2),
    close_date DATE,
    org_id BIGINT NOT NULL REFERENCES organization(org_id) ON DELETE CASCADE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Activity Table
CREATE TABLE IF NOT EXISTS activity (
    activity_id BIGINT PRIMARY KEY,
    activity_type VARCHAR(100),
    description TEXT,
    related_to VARCHAR(50),
    related_id BIGINT,
    org_id BIGINT NOT NULL REFERENCES organization(org_id) ON DELETE CASCADE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Workflow Table
CREATE TABLE IF NOT EXISTS workflow (
    workflow_id BIGINT PRIMARY KEY,
    workflow_name VARCHAR(255) NOT NULL,
    description TEXT,
    trigger_type VARCHAR(100),
    org_id BIGINT NOT NULL REFERENCES organization(org_id) ON DELETE CASCADE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Ticket Table
CREATE TABLE IF NOT EXISTS ticket (
    ticket_id BIGINT PRIMARY KEY,
    ticket_number VARCHAR(50) UNIQUE,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    status VARCHAR(100),
    priority VARCHAR(50),
    org_id BIGINT NOT NULL REFERENCES organization(org_id) ON DELETE CASCADE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Notification Table
CREATE TABLE IF NOT EXISTS notification (
    notification_id BIGINT PRIMARY KEY,
    title VARCHAR(255),
    message TEXT,
    read_flag BOOLEAN DEFAULT false,
    member_id BIGINT REFERENCES member(member_id) ON DELETE CASCADE,
    org_id BIGINT NOT NULL REFERENCES organization(org_id) ON DELETE CASCADE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Role Access Table
CREATE TABLE IF NOT EXISTS role_access (
    role_access_id BIGINT PRIMARY KEY,
    role_id BIGINT NOT NULL REFERENCES role(role_id) ON DELETE CASCADE,
    member_id BIGINT REFERENCES member(member_id) ON DELETE CASCADE,
    module_name VARCHAR(100),
    access_level VARCHAR(50),
    org_id BIGINT NOT NULL REFERENCES organization(org_id) ON DELETE CASCADE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ============================================
-- 6. INSERT DEFAULT ROLES
-- ============================================

INSERT INTO role (role_id, role_name, created_at, updated_at)
VALUES 
    (1, 'Admin', NOW(), NOW()),
    (2, 'Manager', NOW(), NOW()),
    (3, 'Sales Rep', NOW(), NOW()),
    (4, 'User', NOW(), NOW())
ON CONFLICT (role_id) DO NOTHING;

-- ============================================
-- 7. CREATE TEST ORGANIZATION
-- ============================================

INSERT INTO organization (org_id, org_name, org_email, created_at, updated_at)
VALUES (1, 'Test Organization', 'test@org.com', NOW(), NOW())
ON CONFLICT (org_id) DO NOTHING;

-- ============================================
-- 8. INSERT TEST ADMIN USER
-- ============================================

-- Test User Credentials:
-- Email: admin@test.com
-- Password: password123
-- 
-- BCrypt Hash: $2a$10$1I6.slKPw7j/2/Qm7c6h..GS.cJ5/ZVUbN7l4qI3K0kC9fZMQsL.W
-- 
-- NOTE: In production, passwords should be properly hashed using BCrypt.
-- This hash is for development/testing purposes only.

INSERT INTO member (member_id, email, name, password, org_id, role_id, created_at, updated_at)
VALUES (1, 'admin@test.com', 'Admin User', '$2a$10$1I6.slKPw7j/2/Qm7c6h..GS.cJ5/ZVUbN7l4qI3K0kC9fZMQsL.W', 1, 1, NOW(), NOW())
ON CONFLICT (member_id) DO NOTHING;

-- ============================================
-- 9. CREATE INDEXES FOR PERFORMANCE
-- ============================================

CREATE INDEX IF NOT EXISTS idx_member_org_id ON member(org_id);
CREATE INDEX IF NOT EXISTS idx_member_email ON member(email);
CREATE INDEX IF NOT EXISTS idx_member_email_org_id ON member(email, org_id);
CREATE INDEX IF NOT EXISTS idx_lead_org_id ON lead(org_id);
CREATE INDEX IF NOT EXISTS idx_contact_org_id ON contact(org_id);
CREATE INDEX IF NOT EXISTS idx_account_org_id ON account(org_id);
CREATE INDEX IF NOT EXISTS idx_deal_org_id ON deal(org_id);
CREATE INDEX IF NOT EXISTS idx_activity_org_id ON activity(org_id);
CREATE INDEX IF NOT EXISTS idx_ticket_org_id ON ticket(org_id);
CREATE INDEX IF NOT EXISTS idx_notification_member_id ON notification(member_id);
CREATE INDEX IF NOT EXISTS idx_notification_org_id ON notification(org_id);
CREATE INDEX IF NOT EXISTS idx_role_access_role_id ON role_access(role_id);
CREATE INDEX IF NOT EXISTS idx_role_access_org_id ON role_access(org_id);

-- ============================================
-- 10. VERIFICATION QUERIES
-- ============================================

-- Run these queries to verify the setup:
-- SELECT * FROM role;
-- SELECT * FROM organization;
-- SELECT * FROM member;

-- ============================================
-- DATABASE CONFIGURATION
-- ============================================

-- Database Name: vertexcrm
-- User: postgres
-- Password: root (as per application.yml)
-- Host: localhost
-- Port: 5432
-- 
-- Application Configuration (application.yml):
-- spring.datasource.url: jdbc:postgresql://localhost:5432/vertexcrm
-- spring.datasource.username: postgres
-- spring.datasource.password: root
-- spring.jpa.hibernate.ddl-auto: update
-- 
-- Test Login Credentials:
-- Email: admin@test.com
-- Password: password123

