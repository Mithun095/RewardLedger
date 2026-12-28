CREATE TABLE customers (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(255) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    created_at    DATETIME(6)  NOT NULL,
    CONSTRAINT uk_customers_email UNIQUE (email)
);

CREATE TABLE wallets (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    customer_id     BIGINT NOT NULL,
    balance         BIGINT NOT NULL,
    lifetime_points BIGINT NOT NULL,
    CONSTRAINT uk_wallets_customer UNIQUE (customer_id),
    CONSTRAINT fk_wallets_customer FOREIGN KEY (customer_id) REFERENCES customers (id),
    CONSTRAINT ck_wallets_balance CHECK (balance >= 0)
);

-- Append-only: rows are inserted, never updated or deleted.
CREATE TABLE point_transactions (
    id            BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    wallet_id     BIGINT       NOT NULL,
    type          VARCHAR(20)  NOT NULL,
    points        BIGINT       NOT NULL,
    balance_after BIGINT       NOT NULL,
    reference     VARCHAR(100) NOT NULL,
    description   VARCHAR(255) NOT NULL,
    created_at    DATETIME(6)  NOT NULL,
    CONSTRAINT uk_point_transactions_reference UNIQUE (reference),
    CONSTRAINT fk_point_transactions_wallet FOREIGN KEY (wallet_id) REFERENCES wallets (id)
);

CREATE TABLE vouchers (
    id                 BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name               VARCHAR(100) NOT NULL,
    description        VARCHAR(500) NOT NULL,
    points_cost        BIGINT       NOT NULL,
    total_quantity     INT          NOT NULL,
    remaining_quantity INT          NOT NULL,
    max_per_customer   INT          NOT NULL,
    active             BOOLEAN      NOT NULL,
    expires_at         DATETIME(6)  NOT NULL,
    CONSTRAINT ck_vouchers_cost CHECK (points_cost > 0),
    CONSTRAINT ck_vouchers_remaining CHECK (remaining_quantity BETWEEN 0 AND total_quantity)
);

CREATE TABLE claims (
    id              BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    customer_id     BIGINT      NOT NULL,
    voucher_id      BIGINT      NOT NULL,
    code            VARCHAR(20) NOT NULL,
    status          VARCHAR(20) NOT NULL,
    points_spent    BIGINT      NOT NULL,
    idempotency_key VARCHAR(64) NOT NULL,
    created_at      DATETIME(6) NOT NULL,
    CONSTRAINT uk_claims_code UNIQUE (code),
    CONSTRAINT uk_claims_idempotency UNIQUE (customer_id, idempotency_key),
    CONSTRAINT fk_claims_customer FOREIGN KEY (customer_id) REFERENCES customers (id),
    CONSTRAINT fk_claims_voucher FOREIGN KEY (voucher_id) REFERENCES vouchers (id)
);
