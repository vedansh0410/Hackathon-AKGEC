-- FinSight AI — PostgreSQL Init Script
-- Run automatically by Docker on first startup

CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- All tables are auto-created by Hibernate (ddl-auto=update)
-- This file seeds initial data after schema creation

-- You can add seed data here if needed, e.g.:
-- INSERT INTO categories (name, description, icon) VALUES ...
-- (Spring Boot's CommandLineRunner in AppConfig.java handles category seeding)

\echo 'FinSight AI database initialised successfully';
