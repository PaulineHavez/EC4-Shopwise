-- 1. L'utilisateur (id généré, ex: 1)
INSERT INTO USERS (name, last_name, email, phone, password, role, earned_points, created_at, updated_at)
VALUES ('Alice', 'Dupont', 'alice@example.com', '0600000000',
        '$2a$10$wEVIVDzQmymz6U6fGOjVnuIr97hI013WxnXGH5yZh2ujaOMfEaT1e',   -- BCrypt hash of 'Password123!' (dev only)
        'MERCHANT', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 2. The merchant, related to the user
INSERT INTO MERCHANTS (headquarters_address, siret_number, user_id)
VALUES ('12 rue de Paris', '12345678900012', 1);

-- 3. Products, related to the merchant (product 4 is INDISPONIBLE: it cannot be sold)
INSERT INTO PRODUCTS (name, description, price, status, merchant_id, created_at, updated_at) VALUES
                                                                                         ('iPhone 15',          'Latest Apple smartphone', 999.99,  'DISPONIBLE',   1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                                         ('Samsung Galaxy S24', 'Latest Samsung smartphone', 899.99,  'DISPONIBLE',   1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                                         ('MacBook Pro 16"',    'Apple laptop',             2499.99, 'DISPONIBLE',   1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
                                                                                         ('Dell XPS 13',        'Dell ultrabook',           1299.99, 'INDISPONIBLE', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
-- 4. A second merchant (user 2 / merchant 2) with his own product (product 5),
--    used to check that a merchant cannot sell another merchant's products
INSERT INTO USERS (name, last_name, email, phone, password, role, earned_points, created_at, updated_at)
VALUES ('Charlie', 'Bernard', 'charlie@example.com', '0611111111',
        '$2a$10$wEVIVDzQmymz6U6fGOjVnuIr97hI013WxnXGH5yZh2ujaOMfEaT1e',   -- BCrypt hash of 'Password123!' (dev only)
        'MERCHANT', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO MERCHANTS (headquarters_address, siret_number, user_id)
VALUES ('5 avenue de Lyon', '98765432100021', 2);

INSERT INTO PRODUCTS (name, description, price, status, merchant_id, created_at, updated_at) VALUES
    ('Google Pixel 9', 'Google smartphone', 799.99, 'DISPONIBLE', 2, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- 5. Stocks: every product has exactly one stock (product_id is unique)
INSERT INTO STOCKS (product_id, quantity, alert_threshold, updated_at) VALUES
    (1, 10, 2, CURRENT_TIMESTAMP),
    (2,  5, 1, CURRENT_TIMESTAMP),
    (3,  3, 1, CURRENT_TIMESTAMP),
    (4,  0, 0, CURRENT_TIMESTAMP),
    (5,  8, 2, CURRENT_TIMESTAMP);
