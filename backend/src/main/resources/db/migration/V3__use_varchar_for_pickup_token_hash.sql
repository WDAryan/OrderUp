ALTER TABLE pickup_records
    ALTER COLUMN pickup_token_hash TYPE VARCHAR(64)
    USING rtrim(pickup_token_hash)::varchar(64);
