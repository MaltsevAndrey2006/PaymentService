-- liquibase formatted sql

--changeset Maltsev:create-payments_table
CREATE TABLE payments
(
    id             SERIAL PRIMARY KEY,
    user_id        INTEGER        NOT NULL,
    order_id       INTEGER        NOT NULL,
    status         VARCHAR(40)    NOT NULL,
    payment_amount DECIMAL(10, 2) NOT NULL,
    timestamp      TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at     TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP
);
--rollback DROP TABLE payments

--changeset Maltsev:add-idx-to-payments
CREATE INDEX idx_payments_user_id ON payments (user_id);
CREATE INDEX idx_payments_order_id ON payments (order_id);
-- rollback DROP INDEX idx_payment_cards_user_id;
-- rollback DROP INDEX idx_payment_cards_number;