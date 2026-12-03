-- =====================================================================
-- StaySphere - full Oracle 19c installation script (SQL*Plus)
--
--   sqlplus staysphere_user/password@localhost:1521/XEPDB1
--   SQL> @database/run_all.sql
--
-- Run from the repository root so the relative includes resolve.
-- Requires: CREATE TABLE, CREATE SEQUENCE, CREATE VIEW, CREATE PROCEDURE,
--           CREATE TRIGGER and quota on the default tablespace.
--
-- Reporting queries are NOT included because they use bind variables;
-- run database/reports/01_queries.sql interactively.
-- =====================================================================

WHENEVER SQLERROR EXIT SQL.SQLCODE
SET DEFINE OFF
SET SERVEROUTPUT ON SIZE UNLIMITED

PROMPT === 1/9 sequences
@@database/sequences/01_sequences.sql

PROMPT === 2/9 schema (21 tables)
@@database/schema/01_tables.sql

PROMPT === 3/9 indexes
@@database/indexes/01_indexes.sql

PROMPT === 4/9 views
@@database/views/01_views.sql

PROMPT === 5/9 functions
@@database/functions/01_functions.sql

PROMPT === 6/9 error package
@@database/procedures/00_package_errors.sql

PROMPT === 7/9 procedures
@@database/procedures/01_procedures.sql

PROMPT === 8/9 triggers
@@database/triggers/01_triggers.sql

PROMPT === 9/9 sample data
@@database/sample-data/01_sample_data.sql

PROMPT
PROMPT === Installation complete. Verification:
SELECT COUNT(*) AS rooms FROM rooms;
SELECT COUNT(*) AS guests FROM guests;
SELECT COUNT(*) AS staff FROM staff;
SELECT COUNT(*) AS vendors FROM vendors;
SELECT object_type, COUNT(*) AS objects
  FROM user_objects
 WHERE object_type IN ('TABLE', 'SEQUENCE', 'VIEW', 'PROCEDURE', 'FUNCTION', 'TRIGGER')
 GROUP BY object_type
 ORDER BY object_type;

PROMPT See docs/database/README.md for verification queries and rollback steps.
