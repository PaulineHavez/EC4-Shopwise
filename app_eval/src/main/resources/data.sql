-- Seed data (dev only). Ids are UUIDs: they are fixed here so Postman can reference them,
-- while rows created through the API get a random UUID.
-- One prefix per table to keep them readable:
--   USERS 11111111-…, MERCHANTS 22222222-…, PRODUCTS 33333333-…, STOCKS 44444444-…

-- 1. The user Alice (merchant)
INSERT INTO USERS (id, name, last_name, email, phone, password, role, earned_points, created_at, updated_at)
VALUES ('11111111-0000-4000-8000-000000000001', 'Alice', 'Dupont', 'alice@example.com', '0600000000',
        '$2a$10$wEVIVDzQmymz6U6fGOjVnuIr97hI013WxnXGH5yZh2ujaOMfEaT1e',   -- BCrypt hash of 'Password123!' (dev only)
        'MERCHANT', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 2. The merchant, related to the user
INSERT INTO MERCHANTS (id, headquarters_address, siret_number, user_id)
VALUES ('22222222-0000-4000-8000-000000000001', '12 rue de Paris', '12345678900012', '11111111-0000-4000-8000-000000000001');

-- 3. Products, related to the merchant (product …004 is INDISPONIBLE: it cannot be sold)
INSERT INTO PRODUCTS (id, name, description, price, status, merchant_id, created_at, updated_at) VALUES
    ('33333333-0000-4000-8000-000000000001', 'iPhone 15',          'Latest Apple smartphone',   999.99,  'DISPONIBLE',   '22222222-0000-4000-8000-000000000001', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('33333333-0000-4000-8000-000000000002', 'Samsung Galaxy S24', 'Latest Samsung smartphone', 899.99,  'DISPONIBLE',   '22222222-0000-4000-8000-000000000001', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('33333333-0000-4000-8000-000000000003', 'MacBook Pro 16"',    'Apple laptop',              2499.99, 'DISPONIBLE',   '22222222-0000-4000-8000-000000000001', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('33333333-0000-4000-8000-000000000004', 'Dell XPS 13',        'Dell ultrabook',            1299.99, 'INDISPONIBLE', '22222222-0000-4000-8000-000000000001', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 4. A second merchant (Charlie) with his own product (…005),
--    used to check that a merchant cannot sell another merchant's products
INSERT INTO USERS (id, name, last_name, email, phone, password, role, earned_points, created_at, updated_at)
VALUES ('11111111-0000-4000-8000-000000000002', 'Charlie', 'Bernard', 'charlie@example.com', '0611111111',
        '$2a$10$wEVIVDzQmymz6U6fGOjVnuIr97hI013WxnXGH5yZh2ujaOMfEaT1e',   -- BCrypt hash of 'Password123!' (dev only)
        'MERCHANT', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO MERCHANTS (id, headquarters_address, siret_number, user_id)
VALUES ('22222222-0000-4000-8000-000000000002', '5 avenue de Lyon', '98765432100021', '11111111-0000-4000-8000-000000000002');

INSERT INTO PRODUCTS (id, name, description, price, status, merchant_id, created_at, updated_at) VALUES
    ('33333333-0000-4000-8000-000000000005', 'Google Pixel 9', 'Google smartphone', 799.99, 'DISPONIBLE', '22222222-0000-4000-8000-000000000002', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 5. Stocks: every product has exactly one stock (product_id is unique)
INSERT INTO STOCKS (id, product_id, quantity, alert_threshold, updated_at) VALUES
    ('44444444-0000-4000-8000-000000000001', '33333333-0000-4000-8000-000000000001', 10, 2, CURRENT_TIMESTAMP),
    ('44444444-0000-4000-8000-000000000002', '33333333-0000-4000-8000-000000000002',  5, 1, CURRENT_TIMESTAMP),
    ('44444444-0000-4000-8000-000000000003', '33333333-0000-4000-8000-000000000003',  3, 1, CURRENT_TIMESTAMP),
    ('44444444-0000-4000-8000-000000000004', '33333333-0000-4000-8000-000000000004',  0, 0, CURRENT_TIMESTAMP),
    ('44444444-0000-4000-8000-000000000005', '33333333-0000-4000-8000-000000000005',  8, 2, CURRENT_TIMESTAMP);
