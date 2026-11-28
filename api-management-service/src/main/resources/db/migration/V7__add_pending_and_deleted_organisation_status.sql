-- Align the DB enum with the Java OrganisationStatus enum (PENDING, ACTIVE, SUSPENDED, DELETED).
ALTER TYPE organisation_status ADD VALUE IF NOT EXISTS 'PENDING';
ALTER TYPE organisation_status ADD VALUE IF NOT EXISTS 'DELETED';
