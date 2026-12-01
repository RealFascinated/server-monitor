-- servers.status used to persist the ServerStatus ordinal. Hibernate now writes the enum name
-- (@Enumerated(STRING)). Ordinals outside the known set cannot be represented as an enum and become NULL,
-- which the stale-server queries already treat as "not known to be online".
ALTER TABLE servers
    ALTER COLUMN status TYPE TEXT
    USING CASE status
        WHEN 0 THEN 'ONLINE'
        WHEN 1 THEN 'OFFLINE'
        WHEN 2 THEN 'PENDING'
    END;
