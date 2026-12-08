-- MTB-106: every diagnosis field except the patient ID (and the generated diagnosis ID) is optional.
-- Hibernate's ddl-auto=update creates new columns as nullable but never drops a NOT NULL constraint
-- of an existing column, so H2 databases created before MTB-106 are relaxed here. Runs after
-- Hibernate (spring.jpa.defer-datasource-initialization) on every start; repeating it changes nothing.
ALTER TABLE mtb_diagnosis ALTER COLUMN recorded_on SET NULL;
ALTER TABLE mtb_diagnosis ALTER COLUMN icd10_code SET NULL;
ALTER TABLE mtb_diagnosis ALTER COLUMN topography_code SET NULL;
ALTER TABLE mtb_diagnosis_type ALTER COLUMN type_value SET NULL;
ALTER TABLE mtb_diagnosis_type ALTER COLUMN type_date SET NULL;
ALTER TABLE mtb_diagnosis_grading ALTER COLUMN grading_date SET NULL;
ALTER TABLE mtb_diagnosis_staging ALTER COLUMN staging_date SET NULL;
ALTER TABLE mtb_diagnosis_staging ALTER COLUMN method SET NULL;
