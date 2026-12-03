ALTER TABLE pickup_records
    ALTER COLUMN verified_by DROP NOT NULL,
    ALTER COLUMN collected_at DROP NOT NULL,
    ALTER COLUMN collected_at DROP DEFAULT;

ALTER TABLE pickup_records
    ADD CONSTRAINT ck_pickup_records_collection_state CHECK (
        (verified_by IS NULL AND collected_at IS NULL)
        OR (verified_by IS NOT NULL AND collected_at IS NOT NULL)
    );
