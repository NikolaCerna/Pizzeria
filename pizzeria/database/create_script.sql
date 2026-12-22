CREATE DATABASE IF NOT EXISTS pizzeria
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE pizzeria;

-- Používatelia a roly

CREATE TABLE `role` (
                        `id` BIGINT NOT NULL AUTO_INCREMENT,
                        `name` VARCHAR(20) NOT NULL,
                        PRIMARY KEY (`id`),
                        UNIQUE KEY `UK8sewwnpamngi6b1dwaa88askk` (`name`)
) ENGINE=InnoDB;

CREATE TABLE `user` (
                        `id` BIGINT NOT NULL AUTO_INCREMENT,
                        `email` VARCHAR(255) NOT NULL,
                        `password` VARCHAR(255) NOT NULL,
                        `is_active` BIT(1) NOT NULL,
                        `created_at` DATETIME(6) NOT NULL,
                        `updated_at` DATETIME(6) NOT NULL,
                        `deleted_at` DATETIME(6) DEFAULT NULL,
                        `role_id` BIGINT NOT NULL,
                        PRIMARY KEY (`id`),
                        UNIQUE KEY `UKob8kqyqqgmefl0aco34akdtpe` (`email`),
                        CONSTRAINT `FKn82ha3ccdebhokx3a8fgdqeyy`
                            FOREIGN KEY (`role_id`) REFERENCES `role` (`id`)
) ENGINE=InnoDB;

CREATE TABLE `user_profile` (
                                `id` BIGINT NOT NULL AUTO_INCREMENT,
                                `first_name` VARCHAR(45) NOT NULL,
                                `last_name` VARCHAR(45) NOT NULL,
                                `phone` VARCHAR(45) NOT NULL,
                                `user_id` BIGINT NOT NULL,
                                PRIMARY KEY (`id`),
                                UNIQUE KEY `UKebc21hy5j7scdvcjt0jy6xxrv` (`user_id`),
                                CONSTRAINT `FK6kwj5lk78pnhwor4pgosvb51r`
                                    FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB;

CREATE TABLE `address` (
                           `id` BIGINT NOT NULL AUTO_INCREMENT,
                           `is_default` BIT(1) NOT NULL,
                           `street` VARCHAR(150) NOT NULL,
                           `house_number` VARCHAR(45) NOT NULL,
                           `city` VARCHAR(45) NOT NULL,
                           `postal_code` VARCHAR(45) NOT NULL,
                           `country` VARCHAR(45) NOT NULL,
                           `latitude` DECIMAL(9,6) DEFAULT NULL,
                           `longitude` DECIMAL(9,6) DEFAULT NULL,
                           `external_address_id` VARCHAR(100) DEFAULT NULL,
                           `apartment` VARCHAR(45) DEFAULT NULL,
                           `delivery_note` TEXT DEFAULT NULL,
                           `created_at` DATETIME(6) NOT NULL,
                           `updated_at` DATETIME(6) NOT NULL,
                           `deleted_at` DATETIME(6) DEFAULT NULL,
                           `user_id` BIGINT NOT NULL,
                           PRIMARY KEY (`id`),
                           CONSTRAINT `FKda8tuywtf0gb6sedwk7la1pgi`
                               FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB;


-- Ponuka pizze

CREATE TABLE `ingredient` (
                              `id` BIGINT NOT NULL AUTO_INCREMENT,
                              `name` VARCHAR(45) NOT NULL,
                              `price` DECIMAL(10,2) NOT NULL,
                              `is_base` BIT(1) NOT NULL,
                              `is_active` BIT(1) NOT NULL,
                              `is_vegetarian` BIT(1) NOT NULL,
                              `is_vegan` BIT(1) NOT NULL,
                              `created_at` DATETIME(6) NOT NULL,
                              `updated_at` DATETIME(6) NOT NULL,
                              `deleted_at` DATETIME(6) DEFAULT NULL,
                              PRIMARY KEY (`id`),
                              UNIQUE KEY `UKbcuaj97y3iu3t2vj26jg6hijj` (`name`)
) ENGINE=InnoDB;

CREATE TABLE `tag` (
                       `id` BIGINT NOT NULL AUTO_INCREMENT,
                       `name` VARCHAR(45) NOT NULL,
                       `is_active` BIT(1) NOT NULL,
                       `created_at` DATETIME(6) NOT NULL,
                       `updated_at` DATETIME(6) NOT NULL,
                       `deleted_at` DATETIME(6) DEFAULT NULL,
                       PRIMARY KEY (`id`),
                       UNIQUE KEY `UK1wdpsed5kna2y38hnbgrnhi5b` (`name`)
) ENGINE=InnoDB;

CREATE TABLE `pizza_size` (
                              `id` BIGINT NOT NULL AUTO_INCREMENT,
                              `name` VARCHAR(45) NOT NULL,
                              `slug` VARCHAR(45) NOT NULL,
                              `centimetres` INT NOT NULL,
                              `is_active` BIT(1) NOT NULL,
                              `created_at` DATETIME(6) NOT NULL,
                              `updated_at` DATETIME(6) NOT NULL,
                              `deleted_at` DATETIME(6) DEFAULT NULL,
                              PRIMARY KEY (`id`),
                              UNIQUE KEY `UK3mtp1h6v2am6ek3hd2h3p3mgt` (`slug`)
) ENGINE=InnoDB;

CREATE TABLE `pizza` (
                         `id` BIGINT NOT NULL AUTO_INCREMENT,
                         `name` VARCHAR(45) NOT NULL,
                         `slug` VARCHAR(100) NOT NULL,
                         `image_path` VARCHAR(255) NOT NULL,
                         `available` BIT(1) NOT NULL,
                         `created_at` DATETIME(6) NOT NULL,
                         `updated_at` DATETIME(6) NOT NULL,
                         `deleted_at` DATETIME(6) DEFAULT NULL,
                         PRIMARY KEY (`id`),
                         UNIQUE KEY `UKcyq2jc1i4gu2g4q05pv96xmhd` (`slug`)
) ENGINE=InnoDB;

CREATE TABLE `pizza_has_ingredient` (
                                        `pizza_id` BIGINT NOT NULL,
                                        `ingredient_id` BIGINT NOT NULL,
                                        PRIMARY KEY (`pizza_id`, `ingredient_id`),
                                        CONSTRAINT `FKmmfes3nsu3jtvvqenerpj53ss`
                                            FOREIGN KEY (`pizza_id`) REFERENCES `pizza` (`id`),
                                        CONSTRAINT `FKnlei6dspmpotjmydnf4dj26tq`
                                            FOREIGN KEY (`ingredient_id`) REFERENCES `ingredient` (`id`)
) ENGINE=InnoDB;

CREATE TABLE `tag_has_pizza` (
                                 `pizza_id` BIGINT NOT NULL,
                                 `tag_id` BIGINT NOT NULL,
                                 PRIMARY KEY (`pizza_id`, `tag_id`),
                                 CONSTRAINT `FKagi1seox3vv3b0nbv2d2lw2xh`
                                     FOREIGN KEY (`pizza_id`) REFERENCES `pizza` (`id`),
                                 CONSTRAINT `FKlpk0eky8qf9hrmmeipbt8sehn`
                                     FOREIGN KEY (`tag_id`) REFERENCES `tag` (`id`)
) ENGINE=InnoDB;

CREATE TABLE `pizza_variant` (
                                 `id` BIGINT NOT NULL AUTO_INCREMENT,
                                 `pizza_id` BIGINT NOT NULL,
                                 `pizza_size_id` BIGINT NOT NULL,
                                 `price` DECIMAL(10,2) NOT NULL,
                                 `weight_grams` INT NOT NULL,
                                 `is_active` BIT(1) NOT NULL,
                                 PRIMARY KEY (`id`),
                                 UNIQUE KEY `uk_pizza_variant_pizza_size` (`pizza_id`, `pizza_size_id`),
                                 CONSTRAINT `FKfho8gj9kjuaewunxpkpg0uitr`
                                     FOREIGN KEY (`pizza_id`) REFERENCES `pizza` (`id`),
                                 CONSTRAINT `FKijikolujk9ylqc3k5l7joxs4c`
                                     FOREIGN KEY (`pizza_size_id`) REFERENCES `pizza_size` (`id`)
) ENGINE=InnoDB;


-- Košík

CREATE TABLE `cart_item` (
                             `id` BIGINT NOT NULL AUTO_INCREMENT,
                             `quantity` INT NOT NULL,
                             `pizza_variant_id` BIGINT NOT NULL,
                             `user_id` BIGINT NOT NULL,
                             PRIMARY KEY (`id`),
                             UNIQUE KEY `uk_cart_item_user_variant` (`user_id`, `pizza_variant_id`),
                             CONSTRAINT `FKjnaj4sjyqjkr4ivemf9gb25w`
                                 FOREIGN KEY (`user_id`) REFERENCES `user` (`id`),
                             CONSTRAINT `FKs2npkmt3wtg5wflewmso3lovv`
                                 FOREIGN KEY (`pizza_variant_id`) REFERENCES `pizza_variant` (`id`)
) ENGINE=InnoDB;


-- Objednávky

CREATE TABLE `order` (
                         `id` BIGINT NOT NULL AUTO_INCREMENT,
                         `order_number` VARCHAR(45) NOT NULL,
                         `recipient_name` VARCHAR(150) NOT NULL,
                         `phone` VARCHAR(45) NOT NULL,
                         `total_price` DECIMAL(10,2) NOT NULL,
                         `status` VARCHAR(30) NOT NULL,
                         `payment_method` VARCHAR(20) NOT NULL,
                         `paid_at` DATETIME(6) DEFAULT NULL,
                         `created_at` DATETIME(6) NOT NULL,
                         `updated_at` DATETIME(6) NOT NULL,
                         `deleted_at` DATETIME(6) DEFAULT NULL,
                         `customer_id` BIGINT NOT NULL,
                         `cook_id` BIGINT DEFAULT NULL,
                         `courier_id` BIGINT DEFAULT NULL,
                         PRIMARY KEY (`id`),
                         UNIQUE KEY `UK4b9qgonn9wr1584ye6j5acwga` (`order_number`),
                         CONSTRAINT `FKdsq9360hc6vhmcor7d3a6bwfn`
                             FOREIGN KEY (`customer_id`) REFERENCES `user` (`id`),
                         CONSTRAINT `FKqaxfxm7f32b38tka1r8fx7jmy`
                             FOREIGN KEY (`cook_id`) REFERENCES `user` (`id`),
                         CONSTRAINT `FKlk391lqqdyjpgjhshi5rs9atb`
                             FOREIGN KEY (`courier_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB;

CREATE TABLE `order_address` (
                                 `id` BIGINT NOT NULL AUTO_INCREMENT,
                                 `street` VARCHAR(150) NOT NULL,
                                 `house_number` VARCHAR(45) NOT NULL,
                                 `city` VARCHAR(45) NOT NULL,
                                 `postal_code` VARCHAR(45) NOT NULL,
                                 `country` VARCHAR(45) NOT NULL,
                                 `latitude` DECIMAL(9,6) DEFAULT NULL,
                                 `longitude` DECIMAL(9,6) DEFAULT NULL,
                                 `external_address_id` VARCHAR(100) DEFAULT NULL,
                                 `apartment` VARCHAR(45) DEFAULT NULL,
                                 `delivery_note` TEXT DEFAULT NULL,
                                 `order_id` BIGINT NOT NULL,
                                 PRIMARY KEY (`id`),
                                 UNIQUE KEY `UK5f2547nsljs6aapep6dupb7m7` (`order_id`),
                                 CONSTRAINT `FK80hrgjf00r8slrt8mvdkvu61j`
                                     FOREIGN KEY (`order_id`) REFERENCES `order` (`id`)
) ENGINE=InnoDB;

CREATE TABLE `order_item` (
                              `id` BIGINT NOT NULL AUTO_INCREMENT,
                              `pizza_name` VARCHAR(45) NOT NULL,
                              `pizza_ingredients` TEXT NOT NULL,
                              `pizza_size_name` VARCHAR(45) NOT NULL,
                              `pizza_price` DECIMAL(10,2) NOT NULL,
                              `quantity` INT NOT NULL,
                              `order_id` BIGINT NOT NULL,
                              `pizza_variant_id` BIGINT NOT NULL,
                              PRIMARY KEY (`id`),
                              CONSTRAINT `FKs234mi6jususbx4b37k44cipy`
                                  FOREIGN KEY (`order_id`) REFERENCES `order` (`id`),
                              CONSTRAINT `FK4idjneouks9nno0629bx9l6uq`
                                  FOREIGN KEY (`pizza_variant_id`) REFERENCES `pizza_variant` (`id`)
) ENGINE=InnoDB;

CREATE TABLE `order_status_history` (
                                        `id` BIGINT NOT NULL AUTO_INCREMENT,
                                        `order_id` BIGINT NOT NULL,
                                        `changed_by` BIGINT DEFAULT NULL,
                                        `order_status` VARCHAR(30) NOT NULL,
                                        `changed_at` DATETIME(6) NOT NULL,
                                        `customer_seen_at` DATETIME(6) DEFAULT NULL,
                                        PRIMARY KEY (`id`),
                                        CONSTRAINT `FKg1238bwjjfc77i2dn73a1y984`
                                            FOREIGN KEY (`order_id`) REFERENCES `order` (`id`),
                                        CONSTRAINT `FKr2m1gaymoypci9uai1syjx3lm`
                                            FOREIGN KEY (`changed_by`) REFERENCES `user` (`id`)
) ENGINE=InnoDB;