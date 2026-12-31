-- Lochan's Housing App - PostgreSQL / Supabase Production Schema
-- Run this in Supabase SQL Editor before switching to application-prod.properties.

CREATE TABLE IF NOT EXISTS listings (
    id BIGSERIAL PRIMARY KEY,
    country_code VARCHAR(8) NOT NULL,
    city VARCHAR(120) NOT NULL,
    title VARCHAR(200) NOT NULL,
    address VARCHAR(300) NOT NULL,
    description TEXT,
    listing_mode VARCHAR(16) NOT NULL, -- BUY or RENT
    price NUMERIC(18,2) NOT NULL,
    area_avg_price NUMERIC(18,2),
    currency VARCHAR(8) NOT NULL,
    beds INT DEFAULT 1,
    baths INT DEFAULT 1,
    sqft INT DEFAULT 500,
    owner_name VARCHAR(150) NOT NULL,
    owner_id_verified BOOLEAN DEFAULT FALSE,
    proof_doc_hash VARCHAR(128),
    image_hash VARCHAR(128),
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING_AI', -- PENDING_AI, AI_APPROVED, FLAGGED, HIDDEN_REPORTED, REJECTED
    ai_score INT DEFAULT 0,
    ai_notes TEXT,
    report_count INT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_listings_country_city ON listings (country_code, city);
CREATE INDEX IF NOT EXISTS idx_listings_status ON listings (status);

CREATE TABLE IF NOT EXISTS fake_reports (
    id BIGSERIAL PRIMARY KEY,
    listing_id BIGINT NOT NULL REFERENCES listings(id) ON DELETE CASCADE,
    reporter_name VARCHAR(150) NOT NULL,
    reason VARCHAR(120) NOT NULL,
    details TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS escrow_payments (
    id BIGSERIAL PRIMARY KEY,
    listing_id BIGINT,
    buyer_name VARCHAR(150) NOT NULL,
    owner_name VARCHAR(150) NOT NULL,
    country_code VARCHAR(8) NOT NULL,
    currency VARCHAR(8) NOT NULL,
    amount NUMERIC(18,2) NOT NULL,
    fee_type VARCHAR(32) NOT NULL, -- CHAT_FEE, LISTING_FEE, PRO_SUB, HOUSE_PAYMENT
    payment_method VARCHAR(32) NOT NULL, -- STRIPE_ESCROW, CASH
    status VARCHAR(32) NOT NULL, -- HELD_ESCROW, RELEASED_TO_OWNER, REFUNDED_FAKE, PENDING_CASH, CASH_COMPLETE, FROZEN_DISPUTE
    stripe_payment_intent_id VARCHAR(120),
    buyer_confirmed_real BOOLEAN DEFAULT FALSE,
    note TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS promo_codes (
    code VARCHAR(64) PRIMARY KEY,
    discount_percent INT NOT NULL,
    active BOOLEAN DEFAULT TRUE,
    description VARCHAR(255)
);

INSERT INTO promo_codes (code, discount_percent, active, description)
VALUES ('LOCHANFREE', 100, TRUE, 'Lochan Pro free monthly access code')
ON CONFLICT (code) DO NOTHING;
