-- V22__revoke_default_seeded_admin_hash.sql
-- Revoke any admin account still using the legacy V21 committed bootstrap BCrypt hash.

DELETE FROM admin_users
WHERE username = 'Admin'
  AND email = 'admin@mect.org.in'
  AND password_hash = '$2b$12$SRzQWbragzf8WJkfQjkreeoWjGwKaMpvBDWlHCpP02qP7BJN9TGAm';
