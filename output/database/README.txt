Database schema reference

PDF pages 1-4: grouped table diagrams with all columns and PK/FK labels.
Page 5: all 17 foreign-key constraints and cardinalities.
Pages 6-21: actual CREATE TABLE definitions.

create-tables.sql: exact definitions in dependency order, for reference or a separate empty schema. Never run this on the existing application schema; it uses Flyway migrations.
complete-er-diagram.mmd: editable Mermaid ER source with every table and foreign key.

No user records were exported. Some logical references (e.g. notifications.meeting_id and audit actor_id/target_id) have no declared MySQL foreign key and are not depicted as enforced relationships.
