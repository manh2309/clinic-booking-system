CREATE TABLE appointment_payments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    appointment_id BIGINT NOT NULL,
    amount_vnd BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    paid_at DATETIME(6) NULL,
    provider_transaction VARCHAR(32) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_appointment_payment UNIQUE (appointment_id),
    CONSTRAINT uq_payment_provider_transaction UNIQUE (provider_transaction),
    CONSTRAINT fk_payment_appointment FOREIGN KEY (appointment_id) REFERENCES appointments(appointment_id)
);
CREATE INDEX idx_payment_paid_at ON appointment_payments(paid_at);
