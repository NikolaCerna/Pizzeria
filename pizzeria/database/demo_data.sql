USE pizzeria;

SET NAMES utf8mb4;

START TRANSACTION;

SET @demo_now = NOW(6);
SET @now = TIMESTAMPADD(DAY, -30, @demo_now);


-- Roly

INSERT INTO `role` (id, name) VALUES
                                  (1, 'CUSTOMER'),
                                  (2, 'CHEF'),
                                  (3, 'COURIER');


-- Používatelia

INSERT INTO `user`
(id, email, password, is_active, created_at, updated_at, role_id)
VALUES
    (1, 'zakaznik1@example.com',
     '$2b$10$iXmZywHgTG8cznJY/qwiguYPK17VuDtDp5F.w2bovgYhqyEFRzvMq',
     1, @now, @now, 1),

    (2, 'zakaznik2@example.com',
     '$2b$10$WWEMnADjfLk5/.pNnLY2memgUBPPxK8xZ2K/RsStqkBUvM25SNItS',
     1, @now, @now, 1),

    (3, 'kuchar1@example.com',
     '$2b$10$ukqC0WsYg8gsFtuU4bdkeuvtJvrVoAVDWReerozRqUsV/1qVDRGSS',
     1, @now, @now, 2),

    (4, 'kuchar2@example.com',
     '$2b$10$FprER9xITqRTwh8PhxXEo./by2dQBb08yk/rzrqTLebN3eoXNj5ty',
     1, @now, @now, 2),

    (5, 'kurier1@example.com',
     '$2b$10$8zOskCzqqqvg/jrtPywTa.a7zJRH.OFlII4CufLCpBKXe4EdwFo1y',
     1, @now, @now, 3),

    (6, 'kurier2@example.com',
     '$2b$10$DBLt6TmzC/NN3Ii4LZduD.d7KoxBqvYvMZGysdTL/Wxo3IcxlFWoC',
     1, @now, @now, 3);


-- Profily používateľov
-- Fiktívne údaje určené výhradne na testovanie.

INSERT INTO `user_profile`
(id, first_name, last_name, phone, user_id)
VALUES
    (1, 'Adam', 'Novák', '000001', 1),
    (2, 'Emma', 'Horváthová', '000002', 2),
    (3, 'Peter', 'Kováč', '000003', 3),
    (4, 'Martin', 'Varga', '000004', 4),
    (5, 'Michal', 'Baláž', '000005', 5),
    (6, 'Lucia', 'Poláková', '000006', 6);


-- Doručovacie adresy zákazníkov

INSERT INTO `address`
(id, is_default, street, house_number, city, postal_code,
 country, latitude, longitude, external_address_id,
 apartment, delivery_note, created_at, updated_at, user_id)
VALUES
    (1, 1, 'Štefánikova trieda', '1', 'Nitra', '949 01',
     'Slovensko', 48.313387, 18.088085, NULL,
     NULL, 'Prevzatie pred hlavným vchodom.',
     @now, @now, 1),

    (2, 1, 'Napervillská', '5', 'Nitra', '949 01',
     'Slovensko', 48.318820, 18.093460, NULL,
     NULL, 'Prevzatie pri vstupe do obchodného centra.',
     @now, @now, 2);


-- Ingrediencie

INSERT INTO `ingredient`
(id, name, price, is_base, is_active, is_vegetarian,
 is_vegan, created_at, updated_at)
VALUES
    (1, 'Paradajkový základ', 0.60, 1, 1, 1, 1, @now, @now),
    (2, 'Smotanový základ', 0.80, 1, 1, 1, 0, @now, @now),
    (3, 'Syr', 0.90, 0, 1, 1, 0, @now, @now),
    (4, 'Oregano', 0.10, 0, 1, 1, 1, @now, @now),
    (5, 'Mozzarella', 1.10, 0, 1, 1, 0, @now, @now),
    (6, 'Prosciutto', 1.70, 0, 1, 0, 0, @now, @now),
    (7, 'Niva', 1.20, 0, 1, 1, 0, @now, @now),
    (8, 'Šampiňóny', 0.70, 0, 1, 1, 1, @now, @now),
    (9, 'Kukurica', 0.55, 0, 1, 1, 1, @now, @now),
    (10, 'Čierne olivy', 0.65, 0, 1, 1, 1, @now, @now),
    (11, 'Čerstvá paradajka', 0.65, 0, 1, 1, 1, @now, @now),
    (12, 'Brokolica', 0.75, 0, 1, 1, 1, @now, @now),
    (13, 'Slanina', 1.10, 0, 1, 0, 0, @now, @now),
    (14, 'Klobása', 1.20, 0, 1, 0, 0, @now, @now),
    (15, 'Chilli papričky', 0.50, 0, 1, 1, 1, @now, @now),
    (16, 'Červená fazuľa', 0.55, 0, 1, 1, 1, @now, @now),
    (17, 'Morské plody', 2.40, 0, 1, 0, 0, @now, @now),
    (18, 'Eidam', 0.90, 0, 1, 1, 0, @now, @now),
    (19, 'Gouda', 1.00, 0, 1, 1, 0, @now, @now),
    (20, 'Šunka', 1.00, 0, 1, 0, 0, @now, @now),
    (21, 'Saláma', 1.10, 0, 1, 0, 0, @now, @now),
    (22, 'Vajce', 0.60, 0, 1, 1, 0, @now, @now),
    (23, 'Rukola', 0.70, 0, 1, 1, 1, @now, @now),
    (24, 'Ananás', 0.65, 0, 1, 1, 1, @now, @now),
    (25, 'Cibuľa', 0.40, 0, 1, 1, 1, @now, @now),
    (26, 'Bryndza', 1.30, 0, 1, 1, 0, @now, @now),
    (27, 'Cesnak', 0.30, 0, 1, 1, 1, @now, @now);


-- Tagy

INSERT INTO `tag`
(id, name, is_active, created_at, updated_at)
VALUES
    (1, 'Klasická', 1, @now, @now),
    (2, 'Vegetariánska', 1, @now, @now),
    (3, 'Pikantná', 1, @now, @now),
    (4, 'Smotanová', 1, @now, @now),
    (5, 'Morské plody', 1, @now, @now),
    (6, 'Syrová', 1, @now, @now),
    (7, 'Mäsová', 1, @now, @now),
    (8, 'Vegánska', 1, @now, @now);

-- Veľkosti pízz

INSERT INTO `pizza_size`
(id, name, slug, centimetres, is_active, created_at, updated_at)
VALUES
    (1, 'Malá', 'mala', 26, 1, @now, @now),
    (2, 'Stredná', 'stredna', 32, 1, @now, @now),
    (3, 'Veľká', 'velka', 40, 1, @now, @now);


-- Pizze

INSERT INTO `pizza`
(id, name, slug, image_path, available, created_at, updated_at)
VALUES
    (1, 'Margherita', 'margherita',
     '/images/pizzas/margherita.webp', 1, @now, @now),

    (2, 'Bianco', 'bianco',
     '/images/pizzas/bianco.webp', 1, @now, @now),

    (3, 'Vegetariana', 'vegetariana',
     '/images/pizzas/vegetariana.webp', 1, @now, @now),

    (4, 'Mexicana', 'mexicana',
     '/images/pizzas/mexicana.webp', 1, @now, @now),

    (5, 'Di Mare', 'di-mare',
     '/images/pizzas/di-mare.webp', 1, @now, @now),

    (6, 'Quattro Formaggi', 'quattro-formaggi',
     '/images/pizzas/quattro-formaggi.webp', 1, @now, @now),

    (7, 'O Sole Mio', 'o-sole-mio',
     '/images/pizzas/o-sole-mio.webp', 1, @now, @now),

    (8, 'Di Parma', 'di-parma',
     '/images/pizzas/di-parma.webp', 1, @now, @now),

    (9, 'Hawai', 'hawai',
     '/images/pizzas/hawai.webp', 1, @now, @now),

    (10, 'Gazdovská', 'gazdovska',
     '/images/pizzas/gazdovska.webp', 1, @now, @now);


-- Zloženie pízz

INSERT INTO `pizza_has_ingredient`
(pizza_id, ingredient_id)
VALUES

-- Margherita
(1, 1), (1, 3), (1, 4),

-- Bianco
(2, 2), (2, 5), (2, 6), (2, 7), (2, 4),

-- Vegetariana
(3, 1), (3, 3), (3, 8), (3, 9),
(3, 10), (3, 11), (3, 12), (3, 4),

-- Mexicana
(4, 1), (4, 3), (4, 13), (4, 14),
(4, 15), (4, 9), (4, 10), (4, 16), (4, 4),

-- Di Mare
(5, 1), (5, 3), (5, 17), (5, 10), (5, 4),

-- Quattro Formaggi
(6, 1), (6, 5), (6, 7), (6, 18), (6, 19), (6, 4),

-- O Sole Mio
(7, 1), (7, 3), (7, 20), (7, 21),
(7, 13), (7, 22), (7, 4),

-- Di Parma
(8, 1), (8, 3), (8, 6), (8, 11),
(8, 5), (8, 23), (8, 4),

-- Hawai
(9, 1), (9, 3), (9, 20), (9, 24), (9, 4),

-- Gazdovská
(10, 1), (10, 3), (10, 20), (10, 13),
(10, 8), (10, 25), (10, 26), (10, 27), (10, 4);


-- Priradenie tagov

INSERT INTO `tag_has_pizza`
(pizza_id, tag_id)
VALUES
    (1, 1), (1, 2),
    (2, 4), (2, 7),
    (3, 2),
    (4, 3), (4, 7),
    (5, 5),
    (6, 2), (6, 6),
    (7, 1), (7, 7),
    (8, 7),
    (9, 1), (9, 7),
    (10, 7);


-- Varianty pízz, ceny a hmotnosti

INSERT INTO `pizza_variant`
(id, pizza_id, pizza_size_id, price, weight_grams, is_active)
VALUES

-- Margherita
(1, 1, 1, 6.90, 300, 1),
(2, 1, 2, 8.90, 450, 1),
(3, 1, 3, 11.90, 700, 1),

-- Bianco
(4, 2, 1, 8.90, 350, 1),
(5, 2, 2, 10.90, 520, 1),
(6, 2, 3, 14.90, 810, 1),

-- Vegetariana
(7, 3, 1, 7.90, 360, 1),
(8, 3, 2, 9.90, 540, 1),
(9, 3, 3, 13.90, 840, 1),

-- Mexicana
(10, 4, 1, 8.90, 390, 1),
(11, 4, 2, 11.90, 580, 1),
(12, 4, 3, 15.90, 900, 1),

-- Di Mare
(13, 5, 1, 9.90, 350, 1),
(14, 5, 2, 12.90, 530, 1),
(15, 5, 3, 16.90, 820, 1),

-- Quattro Formaggi
(16, 6, 1, 8.90, 340, 1),
(17, 6, 2, 10.90, 510, 1),
(18, 6, 3, 14.90, 790, 1),

-- O Sole Mio
(19, 7, 1, 8.90, 380, 1),
(20, 7, 2, 11.90, 570, 1),
(21, 7, 3, 15.90, 890, 1),

-- Di Parma
(22, 8, 1, 9.90, 350, 1),
(23, 8, 2, 12.90, 520, 1),
(24, 8, 3, 16.90, 810, 1),

-- Hawai
(25, 9, 1, 7.90, 340, 1),
(26, 9, 2, 9.90, 510, 1),
(27, 9, 3, 13.90, 790, 1),

-- Gazdovská
(28, 10, 1, 9.90, 400, 1),
(29, 10, 2, 12.90, 600, 1),
(30, 10, 3, 16.90, 940, 1);


-- Naplnený košík prvého zákazníka

INSERT INTO `cart_item`
(id, quantity, pizza_variant_id, user_id)
VALUES
    (1, 2, 2, 1),
    (2, 1, 17, 1),
    (3, 1, 29, 1);


-- Pomocná dočasná tabuľka objednávok

CREATE TEMPORARY TABLE demo_orders (
    id BIGINT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    cook_id BIGINT NULL,
    courier_id BIGINT NULL,
    status VARCHAR(30) NOT NULL,
    payment_method VARCHAR(20) NOT NULL,
    variant_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    minutes_ago INT NOT NULL
);


-- Demonštračné objednávky

INSERT INTO demo_orders
(id, customer_id, cook_id, courier_id, status,
 payment_method, variant_id, quantity, minutes_ago)
VALUES

-- Aktuálne objednávky
(1, 1, NULL, NULL, 'NEW', 'CASH', 2, 2, 8),
(2, 1, 3, NULL, 'IN_PREPARATION', 'CARD', 23, 1, 18),
(3, 2, 4, NULL, 'READY', 'CARD', 9, 1, 36),
(4, 2, 3, 5, 'OUT_FOR_DELIVERY', 'CASH', 24, 2, 44),

-- Doručené objednávky z predchádzajúcich dní
(5, 1, 3, 5, 'DELIVERED', 'CARD', 2, 1, 1440),
(6, 1, 3, 5, 'DELIVERED', 'CASH', 5, 2, 1770),
(7, 1, 3, 5, 'DELIVERED', 'CASH', 8, 1, 2910),
(8, 1, 3, 5, 'DELIVERED', 'CARD', 11, 2, 4250),
(9, 1, 3, 5, 'DELIVERED', 'CARD', 14, 1, 6840),
(10, 1, 3, 5, 'DELIVERED', 'CASH', 17, 1, 10020),
(11, 1, 3, 5, 'DELIVERED', 'CASH', 20, 2, 19000),
(12, 2, 4, 6, 'DELIVERED', 'CARD', 23, 1, 4350),

-- Zrušená objednávka
(13, 2, NULL, NULL, 'CANCELLED', 'CARD', 26, 1, 2880);


-- Pomocná dočasná tabuľka položiek objednávok

CREATE TEMPORARY TABLE demo_order_items (
    order_id BIGINT NOT NULL,
    variant_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    PRIMARY KEY (order_id, variant_id)
);

INSERT INTO demo_order_items
(order_id, variant_id, quantity)
SELECT id, variant_id, quantity
FROM demo_orders;


-- Niektoré objednávky obsahujú viac rôznych pízz.

INSERT INTO demo_order_items
(order_id, variant_id, quantity)
VALUES
    (4, 2, 1),
    (6, 2, 1),
    (9, 2, 1),
    (12, 2, 1);


-- Vytvorenie objednávok vrátane cien a platieb

INSERT INTO `order`
(id, order_number, recipient_name, total_price, phone,
 status, payment_method, paid_at, created_at, updated_at,
 customer_id, cook_id, courier_id)

SELECT
    d.id,
    CAST(d.id AS CHAR),
    CONCAT(up.first_name, ' ', up.last_name),
    totals.total_price,
    up.phone,
    d.status,
    d.payment_method,

    CASE
        WHEN d.payment_method = 'CARD'
            THEN TIMESTAMPADD(MINUTE, -d.minutes_ago, @demo_now)
        WHEN d.status = 'DELIVERED'
            THEN TIMESTAMPADD(MINUTE, 50 - d.minutes_ago, @demo_now)
        ELSE NULL
        END,

    TIMESTAMPADD(MINUTE, -d.minutes_ago, @demo_now),

    TIMESTAMPADD(
        MINUTE,
            CASE d.status
                WHEN 'NEW' THEN 0
                WHEN 'IN_PREPARATION' THEN 5
                WHEN 'READY' THEN 25
                WHEN 'OUT_FOR_DELIVERY' THEN 30
                WHEN 'DELIVERED' THEN 50
                WHEN 'CANCELLED' THEN 3
                END - d.minutes_ago,
            @demo_now
    ),

    d.customer_id,
    d.cook_id,
    d.courier_id

FROM demo_orders d

         JOIN user_profile up ON up.user_id = d.customer_id

         JOIN (
    SELECT
        di.order_id,
        SUM(pv.price * di.quantity) AS total_price
    FROM demo_order_items di
             JOIN pizza_variant pv ON pv.id = di.variant_id
    GROUP BY di.order_id
) totals ON totals.order_id = d.id

ORDER BY d.id;


-- Historické adresy objednávok

INSERT INTO `order_address`
(order_id, street, house_number, city, postal_code,
 country, latitude, longitude, external_address_id,
 apartment, delivery_note)

SELECT
    o.id,
    a.street,
    a.house_number,
    a.city,
    a.postal_code,
    a.country,
    a.latitude,
    a.longitude,
    a.external_address_id,
    a.apartment,
    a.delivery_note

FROM `order` o

         JOIN demo_orders d ON d.id = o.id

         JOIN address a
              ON a.user_id = o.customer_id
                  AND a.is_default = 1
                  AND a.deleted_at IS NULL;


-- Historické položky objednávok

INSERT INTO `order_item`
(order_id, pizza_variant_id, pizza_name,
 pizza_ingredients, pizza_size_name, pizza_price, quantity)

SELECT
    di.order_id,
    pv.id,
    p.name,

    (
        SELECT GROUP_CONCAT(
                       i.name ORDER BY i.name SEPARATOR ', '
               )
        FROM pizza_has_ingredient pi
                 JOIN ingredient i ON i.id = pi.ingredient_id
        WHERE pi.pizza_id = p.id
    ),

    ps.name,
    pv.price,
    di.quantity

FROM demo_order_items di

         JOIN pizza_variant pv ON pv.id = di.variant_id
         JOIN pizza p ON p.id = pv.pizza_id
         JOIN pizza_size ps ON ps.id = pv.pizza_size_id

ORDER BY di.order_id, pv.id;


-- História stavov objednávok

-- Vytvorenie objednávky

INSERT INTO `order_status_history`
(order_id, changed_by, order_status, changed_at, customer_seen_at)

SELECT
    o.id,
    o.customer_id,
    'NEW',
    o.created_at,
    NULL

FROM `order` o
         JOIN demo_orders d ON d.id = o.id;


-- Prevzatie kuchárom

INSERT INTO `order_status_history`
(order_id, changed_by, order_status, changed_at, customer_seen_at)

SELECT
    o.id,
    o.cook_id,
    'IN_PREPARATION',
    TIMESTAMPADD(MINUTE, 5, o.created_at),

    CASE
        WHEN o.id = 2 THEN NULL
        ELSE TIMESTAMPADD(MINUTE, 6, o.created_at)
        END

FROM `order` o
         JOIN demo_orders d ON d.id = o.id

WHERE o.status IN (
                   'IN_PREPARATION',
                   'READY',
                   'OUT_FOR_DELIVERY',
                   'DELIVERED'
    );


-- Dokončenie prípravy

INSERT INTO `order_status_history`
(order_id, changed_by, order_status, changed_at, customer_seen_at)

SELECT
    o.id,
    o.cook_id,
    'READY',
    TIMESTAMPADD(MINUTE, 25, o.created_at),

    CASE
        WHEN o.id = 3 THEN NULL
        ELSE TIMESTAMPADD(MINUTE, 26, o.created_at)
        END

FROM `order` o
         JOIN demo_orders d ON d.id = o.id

WHERE o.status IN (
                   'READY',
                   'OUT_FOR_DELIVERY',
                   'DELIVERED'
    );


-- Prevzatie kuriérom

INSERT INTO `order_status_history`
(order_id, changed_by, order_status, changed_at, customer_seen_at)

SELECT
    o.id,
    o.courier_id,
    'OUT_FOR_DELIVERY',
    TIMESTAMPADD(MINUTE, 30, o.created_at),

    CASE
        WHEN o.id = 4 THEN NULL
        ELSE TIMESTAMPADD(MINUTE, 31, o.created_at)
        END

FROM `order` o
         JOIN demo_orders d ON d.id = o.id

WHERE o.status IN (
                   'OUT_FOR_DELIVERY',
                   'DELIVERED'
    );


-- Doručenie objednávky

INSERT INTO `order_status_history`
(order_id, changed_by, order_status, changed_at, customer_seen_at)

SELECT
    o.id,
    o.courier_id,
    'DELIVERED',
    TIMESTAMPADD(MINUTE, 50, o.created_at),
    TIMESTAMPADD(MINUTE, 51, o.created_at)

FROM `order` o
         JOIN demo_orders d ON d.id = o.id

WHERE o.status = 'DELIVERED';


-- Zrušenie objednávky zákazníkom

INSERT INTO `order_status_history`
(order_id, changed_by, order_status, changed_at, customer_seen_at)

SELECT
    o.id,
    o.customer_id,
    'CANCELLED',
    TIMESTAMPADD(MINUTE, 3, o.created_at),
    NULL

FROM `order` o
         JOIN demo_orders d ON d.id = o.id

WHERE o.status = 'CANCELLED';


-- Odstránenie pomocných dočasných tabuliek

DROP TEMPORARY TABLE demo_order_items;
DROP TEMPORARY TABLE demo_orders;

COMMIT;