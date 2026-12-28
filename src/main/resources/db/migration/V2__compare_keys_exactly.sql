-- By default MySQL treats 'a1' and 'A1' as equal. Order ids and retry keys must match exactly.
ALTER TABLE point_transactions
    MODIFY reference VARCHAR(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL;

ALTER TABLE claims
    MODIFY idempotency_key VARCHAR(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NOT NULL;

-- Emails still ignore upper and lower case, but 'jose' and 'josé' are now different people.
ALTER TABLE customers
    MODIFY email VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_as_ci NOT NULL;
