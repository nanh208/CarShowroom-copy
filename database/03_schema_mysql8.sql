-- =====================================================================
-- ARES Toys (CarShowroom) — Complete MySQL 8 / MariaDB Schema
-- Generated directly from Hibernate JPA / H2 metadata (73 tables)
-- =====================================================================

CREATE DATABASE IF NOT EXISTS `modelshop` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `modelshop`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `abandoned_cart`;
CREATE TABLE `abandoned_cart` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `email` VARCHAR(255),
  `items_json` MEDIUMTEXT,
  `last_seen` DATETIME(6),
  `name` VARCHAR(255),
  `reminded_at` DATETIME(6),
  `subtotal` BIGINT NOT NULL,
  `user_id` BIGINT,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `affiliate_commission`;
CREATE TABLE `affiliate_commission` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `affiliate_code` VARCHAR(255),
  `affiliate_id` BIGINT,
  `amount` BIGINT NOT NULL,
  `approved_at` DATETIME(6),
  `base` BIGINT NOT NULL,
  `created_at` DATETIME(6),
  `order_code` VARCHAR(255),
  `paid_at` DATETIME(6),
  `pct` DOUBLE NOT NULL,
  `status` VARCHAR(255),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_affiliate_commission_1` (`order_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `app_setting`;
CREATE TABLE `app_setting` (
  `k` VARCHAR(255) NOT NULL,
  `v` MEDIUMTEXT,
  PRIMARY KEY (`k`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `audit_log`;
CREATE TABLE `audit_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `actor` VARCHAR(255),
  `created_at` DATETIME(6),
  `method` VARCHAR(255),
  `path` VARCHAR(255),
  `role` VARCHAR(255),
  `status` INT,
  `summary` VARCHAR(500),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `banner`;
CREATE TABLE `banner` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `active` TINYINT(1) NOT NULL,
  `end_at` DATETIME(6),
  `image` VARCHAR(255),
  `kicker` VARCHAR(255),
  `link` VARCHAR(255),
  `position` VARCHAR(255),
  `sort_order` INT NOT NULL,
  `start_at` DATETIME(6),
  `subtitle` VARCHAR(255),
  `title` VARCHAR(255),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `bot_log`;
CREATE TABLE `bot_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `answer` VARCHAR(4000),
  `created_at` DATETIME(6),
  `intent` VARCHAR(255),
  `matched` TINYINT(1),
  `question` VARCHAR(1000),
  `session` VARCHAR(255),
  `user_id` BIGINT,
  `feedback` INT,
  `model_used` VARCHAR(80),
  `product_id` BIGINT,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `brand`;
CREATE TABLE `brand` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `country` VARCHAR(255),
  `description` VARCHAR(1000),
  `logo_url` VARCHAR(255),
  `name` VARCHAR(255),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_brand_1` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `bundle`;
CREATE TABLE `bundle` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `active` TINYINT(1) NOT NULL,
  `bundle_price` BIGINT NOT NULL,
  `buy_qty` INT NOT NULL,
  `description` VARCHAR(1000),
  `get_qty` INT NOT NULL,
  `kind` VARCHAR(255),
  `sort_order` INT NOT NULL,
  `title` VARCHAR(255),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `bundle_product_ids`;
CREATE TABLE `bundle_product_ids` (
  `bundle_id` BIGINT NOT NULL,
  `product_ids` BIGINT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `category`;
CREATE TABLE `category` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `code` VARCHAR(255),
  `grp` VARCHAR(255),
  `image` VARCHAR(255),
  `name` VARCHAR(255),
  `sort_order` INT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_category_1` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `chat_intent`;
CREATE TABLE `chat_intent` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `active` TINYINT(1),
  `answer` VARCHAR(3000),
  `answer_en` VARCHAR(3000),
  `hits` INT,
  `keywords` VARCHAR(1000),
  `name` VARCHAR(255),
  `quick_replies` VARCHAR(500),
  `quick_replies_en` VARCHAR(500),
  `sort_order` INT,
  `updated_at` DATETIME(6),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `chat_message`;
CREATE TABLE `chat_message` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `content` VARCHAR(2000),
  `created_at` DATETIME(6),
  `customer_name` VARCHAR(255),
  `from_admin` TINYINT(1) NOT NULL,
  `session_id` VARCHAR(255),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `email_log`;
CREATE TABLE `email_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `body` MEDIUMTEXT,
  `created_at` DATETIME(6),
  `kind` VARCHAR(255),
  `subject` VARCHAR(255),
  `to_addr` VARCHAR(255),
  `delivery_status` VARCHAR(255),
  `sent_at` DATETIME(6),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `flash_sale`;
CREATE TABLE `flash_sale` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `active` TINYINT(1) NOT NULL,
  `end_time` DATETIME(6),
  `product_id` BIGINT,
  `product_name` VARCHAR(255),
  `quota` INT NOT NULL,
  `sale_price` BIGINT NOT NULL,
  `sold` INT NOT NULL,
  `start_time` DATETIME(6),
  `variant_id` BIGINT,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `gift_card`;
CREATE TABLE `gift_card` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `active` TINYINT(1) NOT NULL,
  `balance` BIGINT NOT NULL,
  `buyer_user_id` BIGINT,
  `code` VARCHAR(255),
  `created_at` DATETIME(6),
  `expires_at` DATETIME(6),
  `initial` BIGINT NOT NULL,
  `message` VARCHAR(255),
  `redeemed_by_user_id` BIGINT,
  `payment_ref` VARCHAR(255),
  `recipient_email` VARCHAR(255),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_gift_card_1` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `job_run`;
CREATE TABLE `job_run` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `job` VARCHAR(255),
  `ms` BIGINT,
  `ok` TINYINT(1),
  `result` VARCHAR(1000),
  `started_at` DATETIME(6),
  `trigger` VARCHAR(255),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `lookbook`;
CREATE TABLE `lookbook` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `accent` VARCHAR(255),
  `active` TINYINT(1),
  `cover` VARCHAR(255),
  `created_at` DATETIME(6),
  `description` VARCHAR(3000),
  `slug` VARCHAR(255),
  `sort_order` INT,
  `subtitle` VARCHAR(255),
  `title` VARCHAR(255),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_lookbook_1` (`slug`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `lookbook_product_ids`;
CREATE TABLE `lookbook_product_ids` (
  `lookbook_id` BIGINT NOT NULL,
  `product_ids` BIGINT,
  `product_ids_order` INT NOT NULL,
  PRIMARY KEY (`lookbook_id`, `product_ids_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `order_note`;
CREATE TABLE `order_note` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `author` VARCHAR(255),
  `created_at` DATETIME(6),
  `order_id` BIGINT,
  `text` VARCHAR(2000),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `password_reset_token`;
CREATE TABLE `password_reset_token` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `code` VARCHAR(12) NOT NULL,
  `created_at` DATETIME(6),
  `email` VARCHAR(255) NOT NULL,
  `expires_at` DATETIME(6) NOT NULL,
  `used` TINYINT(1) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `payment_transactions`;
CREATE TABLE `payment_transactions` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `amount` BIGINT NOT NULL,
  `content` VARCHAR(500),
  `created_at` DATETIME(6),
  `external_id` VARCHAR(120) NOT NULL,
  `order_code` VARCHAR(255),
  `provider` VARCHAR(20) NOT NULL,
  `raw_payload` MEDIUMTEXT,
  `result` VARCHAR(40),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_payment_transactions_1` (`provider`, `external_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `payment_txn`;
CREATE TABLE `payment_txn` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `amount` BIGINT NOT NULL,
  `bank_code` VARCHAR(255),
  `completed_at` DATETIME(6),
  `created_at` DATETIME(6),
  `expires_at` DATETIME(6),
  `gateway_txn_no` VARCHAR(255),
  `gw_create_date` VARCHAR(255),
  `ipn_count` INT NOT NULL,
  `method` VARCHAR(255),
  `mode` VARCHAR(255),
  `note` VARCHAR(1000),
  `order_code` VARCHAR(255),
  `provider` VARCHAR(255),
  `refunded_amount` BIGINT,
  `response_code` VARCHAR(255),
  `status` VARCHAR(255),
  `txn_ref` VARCHAR(255),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_payment_txn_1` (`txn_ref`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `post`;
CREATE TABLE `post` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `author` VARCHAR(255),
  `content_html` MEDIUMTEXT,
  `content_html_en` MEDIUMTEXT,
  `cover_image` VARCHAR(255),
  `created_at` DATETIME(6),
  `excerpt` VARCHAR(500),
  `excerpt_en` VARCHAR(500),
  `kind` VARCHAR(255),
  `published_at` DATETIME(6),
  `seo_description` VARCHAR(300),
  `seo_title` VARCHAR(255),
  `slug` VARCHAR(255) NOT NULL,
  `status` VARCHAR(255),
  `title` VARCHAR(255) NOT NULL,
  `title_en` VARCHAR(255),
  `updated_at` DATETIME(6),
  `video_url` VARCHAR(255),
  `views` INT,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_post_1` (`slug`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `post_products`;
CREATE TABLE `post_products` (
  `post_id` BIGINT NOT NULL,
  `product_id` BIGINT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `post_tags`;
CREATE TABLE `post_tags` (
  `post_id` BIGINT NOT NULL,
  `tag` VARCHAR(255)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `pos_shifts`;
CREATE TABLE `pos_shifts` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `bank_qr_sales` BIGINT NOT NULL,
  `card_sales` BIGINT NOT NULL,
  `cash_difference` BIGINT,
  `cash_sales` BIGINT NOT NULL,
  `closing_cash` BIGINT,
  `created_at` DATETIME(6),
  `end_time` DATETIME(6),
  `expected_cash` BIGINT NOT NULL,
  `item_count` INT NOT NULL,
  `notes` VARCHAR(2000),
  `opening_cash` BIGINT NOT NULL,
  `order_count` INT NOT NULL,
  `other_sales` BIGINT NOT NULL,
  `shift_code` VARCHAR(255) NOT NULL,
  `staff_email` VARCHAR(255),
  `staff_id` BIGINT,
  `staff_name` VARCHAR(255),
  `start_time` DATETIME(6),
  `status` VARCHAR(255),
  `total_sales` BIGINT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_pos_shifts_1` (`shift_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `pre_order`;
CREATE TABLE `pre_order` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6),
  `deposit` BIGINT,
  `email` VARCHAR(255),
  `name` VARCHAR(255),
  `note` VARCHAR(255),
  `notified_at` DATETIME(6),
  `phone` VARCHAR(255),
  `product_id` BIGINT,
  `product_name` VARCHAR(255),
  `qty` INT,
  `status` VARCHAR(255),
  `user_id` BIGINT,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `price_history`;
CREATE TABLE `price_history` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `at` DATETIME(6),
  `price` BIGINT NOT NULL,
  `product_id` BIGINT,
  `old_price` BIGINT,
  `recorded_at` DATETIME(6),
  `source` VARCHAR(32),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `product`;
CREATE TABLE `product` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `active` TINYINT(1) NOT NULL,
  `age_min` INT NOT NULL,
  `base_color` VARCHAR(255),
  `created_at` DATETIME(6),
  `description` VARCHAR(3000),
  `featured` TINYINT(1) NOT NULL,
  `grp` VARCHAR(255),
  `has_variants` TINYINT(1) NOT NULL,
  `is_new` TINYINT(1) NOT NULL,
  `material` VARCHAR(255),
  `model3d` VARCHAR(255),
  `name` VARCHAR(255),
  `old_price` BIGINT,
  `preorder` TINYINT(1),
  `preorder_deposit` BIGINT,
  `price` BIGINT NOT NULL,
  `rating` DOUBLE NOT NULL,
  `release_date` DATE,
  `review_count` INT NOT NULL,
  `scale` VARCHAR(255),
  `sku` VARCHAR(255),
  `sold` INT NOT NULL,
  `stock` INT NOT NULL,
  `type` VARCHAR(255),
  `video_url` VARCHAR(255),
  `view360` VARCHAR(255),
  `warranty_months` INT NOT NULL,
  `brand_id` BIGINT,
  `hazardous` TINYINT(1),
  `hazardous_fee` BIGINT,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_product_1` (`sku`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `product_images`;
CREATE TABLE `product_images` (
  `product_id` BIGINT NOT NULL,
  `images` VARCHAR(255),
  `images_order` INT NOT NULL,
  PRIMARY KEY (`product_id`, `images_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `product_specs`;
CREATE TABLE `product_specs` (
  `product_id` BIGINT NOT NULL,
  `spec_value` VARCHAR(255),
  `spec_key` VARCHAR(255) NOT NULL,
  PRIMARY KEY (`product_id`, `spec_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `product_variant`;
CREATE TABLE `product_variant` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `active` TINYINT(1) NOT NULL,
  `color` VARCHAR(255),
  `image` VARCHAR(255),
  `name` VARCHAR(255),
  `old_price` BIGINT,
  `price` BIGINT NOT NULL,
  `stock` INT NOT NULL,
  `product_id` BIGINT NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `product_view`;
CREATE TABLE `product_view` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `count` INT,
  `product_id` BIGINT,
  `user_id` BIGINT,
  `viewed_at` DATETIME(6),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_product_view_1` (`user_id`, `product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `promotion`;
CREATE TABLE `promotion` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `active` TINYINT(1) NOT NULL,
  `amount` BIGINT NOT NULL,
  `banner_color` VARCHAR(255),
  `code` VARCHAR(255),
  `description` VARCHAR(1000),
  `discount_percent` INT NOT NULL,
  `end_date` DATE,
  `is_public` TINYINT(1) NOT NULL,
  `kind` TEXT,
  `max_discount` BIGINT NOT NULL,
  `min_order` BIGINT NOT NULL,
  `start_date` DATE,
  `title` VARCHAR(255),
  `usage_limit` INT NOT NULL,
  `used_count` INT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_promotion_1` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `purchase_order`;
CREATE TABLE `purchase_order` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6),
  `items_json` MEDIUMTEXT,
  `note` VARCHAR(255),
  `received_at` DATETIME(6),
  `status` VARCHAR(255),
  `supplier` VARCHAR(255),
  `total_cost` BIGINT NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `push_sub`;
CREATE TABLE `push_sub` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `auth` VARCHAR(255),
  `created_at` DATETIME(6),
  `endpoint` VARCHAR(600),
  `failures` INT NOT NULL,
  `last_sent_at` DATETIME(6),
  `last_status` VARCHAR(255),
  `p256dh` VARCHAR(255),
  `sent` INT NOT NULL,
  `user_id` BIGINT,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_push_sub_1` (`endpoint`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `referral`;
CREATE TABLE `referral` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `code` VARCHAR(255),
  `created_at` DATETIME(6),
  `max_uses` INT NOT NULL,
  `owner_user_id` BIGINT,
  `reward_points` INT NOT NULL,
  `uses` INT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_referral_1` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `review_vote`;
CREATE TABLE `review_vote` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `helpful` TINYINT(1) NOT NULL,
  `review_id` BIGINT,
  `user_id` BIGINT,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_review_vote_1` (`review_id`, `user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `saved_cart`;
CREATE TABLE `saved_cart` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `items_json` MEDIUMTEXT,
  `name` VARCHAR(255),
  `updated_at` DATETIME(6),
  `user_id` BIGINT,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `shipment`;
CREATE TABLE `shipment` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `box_size` VARCHAR(255),
  `carrier` VARCHAR(255),
  `cod_amount` BIGINT,
  `cod_fee` BIGINT,
  `created_at` DATETIME(6),
  `delivered_at` DATETIME(6),
  `fee` BIGINT,
  `order_code` VARCHAR(255),
  `order_id` BIGINT,
  `packages` INT,
  `packed_at` DATETIME(6),
  `packed_by` VARCHAR(255),
  `pick_started_at` DATETIME(6),
  `picked_at` DATETIME(6),
  `picked_by` VARCHAR(255),
  `service` VARCHAR(255),
  `shipped_at` DATETIME(6),
  `shipped_by` VARCHAR(255),
  `stage` VARCHAR(255),
  `tracking_no` VARCHAR(255),
  `weight_grams` INT,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_shipment_1` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `shipment_picked`;
CREATE TABLE `shipment_picked` (
  `shipment_id` BIGINT NOT NULL,
  `picked` INT,
  `picked_key` BIGINT NOT NULL,
  PRIMARY KEY (`shipment_id`, `picked_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `staff_commission_tx`;
CREATE TABLE `staff_commission_tx` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `amount` BIGINT NOT NULL,
  `created_at` DATETIME(6),
  `created_by` VARCHAR(255),
  `note` VARCHAR(1000),
  `order_code` VARCHAR(255),
  `order_id` BIGINT,
  `rate` DOUBLE NOT NULL,
  `staff_id` BIGINT,
  `staff_name` VARCHAR(255),
  `tx_type` VARCHAR(255),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `staff_debts`;
CREATE TABLE `staff_debts` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `amount` BIGINT NOT NULL,
  `created_at` DATETIME(6),
  `created_by` VARCHAR(255),
  `debt_type` VARCHAR(255),
  `due_date` DATE,
  `paid_amount` BIGINT NOT NULL,
  `payment_history_json` VARCHAR(4000),
  `reason` VARCHAR(2000),
  `remaining_amount` BIGINT NOT NULL,
  `staff_email` VARCHAR(255),
  `staff_id` BIGINT,
  `staff_name` VARCHAR(255),
  `status` VARCHAR(255),
  `updated_at` DATETIME(6),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `stock_movement`;
CREATE TABLE `stock_movement` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `after` INT NOT NULL,
  `by_user` VARCHAR(255),
  `created_at` DATETIME(6),
  `delta` INT NOT NULL,
  `product_id` BIGINT,
  `product_name` VARCHAR(255),
  `reason` VARCHAR(255),
  `variant_id` BIGINT,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `stock_notify`;
CREATE TABLE `stock_notify` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6),
  `email` VARCHAR(255),
  `product_id` BIGINT,
  `sent` TINYINT(1),
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `subscriber`;
CREATE TABLE `subscriber` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6),
  `email` VARCHAR(255),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_subscriber_1` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `users`;
CREATE TABLE `users` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `avatar_url` VARCHAR(255),
  `birthday` DATE,
  `birthday_year_claimed` INT,
  `checkin_streak` INT,
  `created_at` DATETIME(6),
  `email` VARCHAR(255) NOT NULL,
  `full_name` VARCHAR(255),
  `last_checkin` DATE,
  `last_spin` DATE,
  `locked` TINYINT(1) NOT NULL,
  `password` VARCHAR(255),
  `phone` VARCHAR(255),
  `points` INT NOT NULL,
  `preferred_payment` VARCHAR(255),
  `provider` VARCHAR(255),
  `referred_by` BIGINT,
  `role` TEXT,
  `staff_note` VARCHAR(2000),
  `store_credit` BIGINT,
  `tier` VARCHAR(255),
  `totp_enabled` TINYINT(1),
  `totp_secret` VARCHAR(255),
  `auto_assign_orders` TINYINT(1),
  `commission_rate` DOUBLE,
  `department` VARCHAR(255),
  `employment_status` VARCHAR(255),
  `facebook_id` VARCHAR(255),
  `google_id` VARCHAR(255),
  `hire_date` DATE,
  `monthly_sales_target` BIGINT,
  `staff_code` VARCHAR(255),
  `total_commission_paid` BIGINT,
  `vip_card_number` VARCHAR(255),
  `garage_bio` VARCHAR(500),
  `garage_slug` VARCHAR(64),
  `garage_title` VARCHAR(120),
  `garage_public` TINYINT(1),
  `email_verified` TINYINT(1),
  `token_version` INT,
  `base_salary` BIGINT,
  `hourly_rate` BIGINT,
  `meal_allowance` BIGINT,
  `standard_work_days` INT,
  `default_shift` VARCHAR(32),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_users_1` (`email`),
  UNIQUE KEY `uk_users_2` (`garage_slug`),
  UNIQUE KEY `uk_users_3` (`facebook_id`),
  UNIQUE KEY `uk_users_4` (`google_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `user_pref`;
CREATE TABLE `user_pref` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `k` VARCHAR(255),
  `updated_at` DATETIME(6),
  `user_id` BIGINT,
  `v` VARCHAR(4000),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_pref_1` (`user_id`, `k`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `user_tags`;
CREATE TABLE `user_tags` (
  `user_id` BIGINT NOT NULL,
  `tags` VARCHAR(255)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `warehouse_stock`;
CREATE TABLE `warehouse_stock` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `product_id` BIGINT,
  `qty` INT,
  `warehouse` VARCHAR(255),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_warehouse_stock_1` (`product_id`, `warehouse`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `watch_alert`;
CREATE TABLE `watch_alert` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `base_price` BIGINT,
  `created_at` DATETIME(6),
  `email` VARCHAR(255),
  `fired` TINYINT(1),
  `fired_at` DATETIME(6),
  `fired_price` BIGINT,
  `kind` VARCHAR(255),
  `product_id` BIGINT,
  `target_price` BIGINT,
  `user_id` BIGINT,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `address`;
CREATE TABLE `address` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `city` VARCHAR(255),
  `district` VARCHAR(255),
  `is_default` TINYINT(1) NOT NULL,
  `label` VARCHAR(255),
  `line` VARCHAR(255),
  `phone` VARCHAR(255),
  `receiver_name` VARCHAR(255),
  `ward` VARCHAR(255),
  `user_id` BIGINT NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `affiliate`;
CREATE TABLE `affiliate` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `clicks` BIGINT NOT NULL,
  `code` VARCHAR(255),
  `commission_pct` DOUBLE NOT NULL,
  `created_at` DATETIME(6),
  `payout_info` VARCHAR(300),
  `status` VARCHAR(255),
  `user_id` BIGINT,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_affiliate_1` (`user_id`),
  UNIQUE KEY `uk_affiliate_2` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `auction`;
CREATE TABLE `auction` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `bid_count` INT NOT NULL,
  `brand_name` VARCHAR(255),
  `cancelled` TINYINT(1) NOT NULL,
  `created_at` DATETIME(6),
  `current_price` BIGINT NOT NULL,
  `description` VARCHAR(3000),
  `end_time` DATETIME(6),
  `finalized` TINYINT(1) NOT NULL,
  `mileage` VARCHAR(255),
  `min_increment` BIGINT NOT NULL,
  `order_code` VARCHAR(255),
  `start_price` BIGINT NOT NULL,
  `start_time` DATETIME(6),
  `title` VARCHAR(255),
  `model_year` INT,
  `winner_id` BIGINT,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `auction_images`;
CREATE TABLE `auction_images` (
  `auction_id` BIGINT NOT NULL,
  `images` VARCHAR(255),
  `images_order` INT NOT NULL,
  PRIMARY KEY (`auction_id`, `images_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `auction_proxy_bid`;
CREATE TABLE `auction_proxy_bid` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6),
  `max_amount` BIGINT NOT NULL,
  `updated_at` DATETIME(6),
  `auction_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_auction_proxy_bid_1` (`auction_id`, `user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `auction_specs`;
CREATE TABLE `auction_specs` (
  `auction_id` BIGINT NOT NULL,
  `spec_value` VARCHAR(255),
  `spec_key` VARCHAR(255) NOT NULL,
  PRIMARY KEY (`auction_id`, `spec_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `bid`;
CREATE TABLE `bid` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `amount` BIGINT NOT NULL,
  `bidder_name` VARCHAR(255),
  `created_at` DATETIME(6),
  `auction_id` BIGINT NOT NULL,
  `user_id` BIGINT NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `garage_item`;
CREATE TABLE `garage_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `acquired_date` DATE,
  `brand_name` VARCHAR(255),
  `condition_grade` VARCHAR(32),
  `created_at` DATETIME(6),
  `edition_number` VARCHAR(255),
  `estimated_value` BIGINT NOT NULL,
  `for_trade` TINYINT(1) NOT NULL,
  `image_url` VARCHAR(255),
  `notes` VARCHAR(1000),
  `order_code` VARCHAR(255),
  `product_id` BIGINT,
  `purchase_price` BIGINT NOT NULL,
  `scale` VARCHAR(255),
  `shelf_name` VARCHAR(255),
  `title` VARCHAR(255) NOT NULL,
  `user_id` BIGINT NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `notification`;
CREATE TABLE `notification` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `body` VARCHAR(1000),
  `created_at` DATETIME(6),
  `kind` VARCHAR(255),
  `link` VARCHAR(255),
  `read` TINYINT(1) NOT NULL,
  `title` VARCHAR(255),
  `user_id` BIGINT,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `orders`;
CREATE TABLE `orders` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `bundle_discount` BIGINT,
  `buyer_name` VARCHAR(255),
  `cancel_reason` VARCHAR(255),
  `carrier` VARCHAR(255),
  `city` VARCHAR(255),
  `client_ip` VARCHAR(255),
  `code` VARCHAR(255),
  `created_at` DATETIME(6),
  `credit_used` BIGINT,
  `discount` BIGINT NOT NULL,
  `email` VARCHAR(255),
  `eta_from` DATE,
  `eta_to` DATE,
  `fraud_reasons` VARCHAR(1000),
  `fraud_reviewed_at` DATETIME(6),
  `fraud_reviewed_by` VARCHAR(255),
  `fraud_score` INT,
  `fraud_status` VARCHAR(255),
  `gift_fee` BIGINT,
  `gift_message` VARCHAR(300),
  `gift_wrap` TINYINT(1),
  `guest` TINYINT(1),
  `installment_months` INT NOT NULL,
  `monthly_installment` BIGINT NOT NULL,
  `note` VARCHAR(1000),
  `paid_amount` BIGINT NOT NULL,
  `paid_at` DATETIME(6),
  `payment_method` VARCHAR(32),
  `payment_status` TEXT,
  `phone` VARCHAR(255),
  `points_discount` BIGINT NOT NULL,
  `points_earned` INT NOT NULL,
  `points_used` INT NOT NULL,
  `promo_code` VARCHAR(255),
  `refunded_amount` BIGINT,
  `shipping_address` VARCHAR(255),
  `shipping_fee` BIGINT NOT NULL,
  `shipping_method` VARCHAR(255),
  `status` TEXT,
  `subtotal` BIGINT NOT NULL,
  `total` BIGINT NOT NULL,
  `tracking_no` VARCHAR(255),
  `transaction_ref` VARCHAR(255),
  `user_id` BIGINT,
  `carrier_name` VARCHAR(255),
  `cash_change` BIGINT,
  `cash_given` BIGINT,
  `channel` VARCHAR(255),
  `commission_amount` BIGINT,
  `commission_rate` DOUBLE,
  `commission_status` VARCHAR(255),
  `company_address` VARCHAR(255),
  `company_email` VARCHAR(255),
  `company_name` VARCHAR(255),
  `company_tax_code` VARCHAR(255),
  `has_hazardous` TINYINT(1),
  `hazardous_fee` BIGINT,
  `hazardous_note` VARCHAR(500),
  `manager_approved_by` VARCHAR(255),
  `manager_discount_amount` BIGINT,
  `manager_discount_reason` VARCHAR(255),
  `pos_payment_method` VARCHAR(255),
  `require_vat_invoice` TINYINT(1),
  `shift_id` BIGINT,
  `shipping_distance_km` DOUBLE,
  `staff_id` BIGINT,
  `staff_name` VARCHAR(255),
  `vat_amount` BIGINT,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_orders_1` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `order_item`;
CREATE TABLE `order_item` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `flash_sale` TINYINT(1) NOT NULL,
  `image` VARCHAR(255),
  `options` VARCHAR(500),
  `product_id` BIGINT,
  `product_name` VARCHAR(255),
  `quantity` INT NOT NULL,
  `sku` VARCHAR(255),
  `unit_price` BIGINT NOT NULL,
  `variant_id` BIGINT,
  `variant_name` VARCHAR(255),
  `warranty_months` INT NOT NULL,
  `order_id` BIGINT,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `point_tx`;
CREATE TABLE `point_tx` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `created_at` DATETIME(6),
  `delta` INT NOT NULL,
  `reason` VARCHAR(255),
  `user_id` BIGINT,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `product_subscription`;
CREATE TABLE `product_subscription` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `buyer_name` VARCHAR(255),
  `city` VARCHAR(255),
  `created_at` DATETIME(6),
  `discount_pct` INT NOT NULL,
  `fail_count` INT NOT NULL,
  `image` VARCHAR(255),
  `interval_days` INT NOT NULL,
  `last_error` VARCHAR(500),
  `last_order_code` VARCHAR(255),
  `last_run_at` DATETIME(6),
  `next_run_at` DATETIME(6),
  `payment_method` TEXT,
  `phone` VARCHAR(255),
  `product_id` BIGINT,
  `product_name` VARCHAR(255),
  `quantity` INT NOT NULL,
  `runs` INT NOT NULL,
  `shipping_address` VARCHAR(255),
  `status` VARCHAR(255),
  `unit_price` BIGINT NOT NULL,
  `variant_id` BIGINT,
  `user_id` BIGINT,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `question`;
CREATE TABLE `question` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `answer` VARCHAR(2000),
  `answered_at` DATETIME(6),
  `answered_by` VARCHAR(255),
  `author_name` VARCHAR(255),
  `created_at` DATETIME(6),
  `product_id` BIGINT,
  `product_name` VARCHAR(255),
  `question` VARCHAR(1000),
  `visible` TINYINT(1) NOT NULL,
  `user_id` BIGINT,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `return_request`;
CREATE TABLE `return_request` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `admin_note` VARCHAR(1000),
  `created_at` DATETIME(6),
  `customer_name` VARCHAR(255),
  `kind` VARCHAR(255),
  `order_code` VARCHAR(255),
  `reason` VARCHAR(1000),
  `refund_amount` BIGINT NOT NULL,
  `status` TEXT,
  `updated_at` DATETIME(6),
  `order_id` BIGINT,
  `user_id` BIGINT,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `return_request_images`;
CREATE TABLE `return_request_images` (
  `return_request_id` BIGINT NOT NULL,
  `images` VARCHAR(255),
  `images_order` INT NOT NULL,
  PRIMARY KEY (`return_request_id`, `images_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `review`;
CREATE TABLE `review` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `approved` TINYINT(1) NOT NULL,
  `author_name` VARCHAR(255),
  `comment` VARCHAR(2000),
  `created_at` DATETIME(6),
  `helpful` INT,
  `product_id` BIGINT,
  `product_name` VARCHAR(255),
  `rating` INT NOT NULL,
  `variant_name` VARCHAR(255),
  `verified` TINYINT(1) NOT NULL,
  `user_id` BIGINT,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `review_images`;
CREATE TABLE `review_images` (
  `review_id` BIGINT NOT NULL,
  `images` VARCHAR(255),
  `images_order` INT NOT NULL,
  PRIMARY KEY (`review_id`, `images_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `ticket`;
CREATE TABLE `ticket` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `category` VARCHAR(255),
  `code` VARCHAR(255),
  `created_at` DATETIME(6),
  `order_code` VARCHAR(255),
  `status` TEXT,
  `subject` VARCHAR(255),
  `updated_at` DATETIME(6),
  `user_id` BIGINT,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_ticket_1` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `ticket_message`;
CREATE TABLE `ticket_message` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `author` VARCHAR(255),
  `content` VARCHAR(3000),
  `created_at` DATETIME(6),
  `from_staff` TINYINT(1) NOT NULL,
  `ticket_id` BIGINT,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `ticket_message_attachments`;
CREATE TABLE `ticket_message_attachments` (
  `ticket_message_id` BIGINT NOT NULL,
  `attachments` VARCHAR(255)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `customer_order_timeline`;
CREATE TABLE `customer_order_timeline` (
  `customer_order_id` BIGINT NOT NULL,
  `timeline` DATETIME(6),
  `timeline_key` VARCHAR(255) NOT NULL,
  PRIMARY KEY (`customer_order_id`, `timeline_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `staff_attendance`;
CREATE TABLE `staff_attendance` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `staff_id` BIGINT,
  `staff_name` VARCHAR(255),
  `staff_code` VARCHAR(255),
  `role` VARCHAR(64),
  `work_date` DATE,
  `shift_type` VARCHAR(32),
  `work_mode` VARCHAR(32),
  `check_in_at` DATETIME(6),
  `check_out_at` DATETIME(6),
  `worked_minutes` INT,
  `overtime_minutes` INT,
  `late_minutes` INT,
  `early_leave_minutes` INT,
  `work_units` DOUBLE,
  `status` VARCHAR(32),
  `check_in_ip` VARCHAR(128),
  `note` VARCHAR(500),
  `checkout_note` VARCHAR(500),
  `adjusted_by` VARCHAR(255),
  `created_at` DATETIME(6),
  PRIMARY KEY (`id`),
  KEY `idx_staff_attendance_staff_date` (`staff_id`, `work_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `staff_bonus_penalty`;
CREATE TABLE `staff_bonus_penalty` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `staff_id` BIGINT,
  `staff_name` VARCHAR(255),
  `period_month` VARCHAR(16),
  `kind` VARCHAR(32),
  `category` VARCHAR(64),
  `amount` BIGINT NOT NULL,
  `reason` VARCHAR(1000),
  `created_by` VARCHAR(255),
  `created_at` DATETIME(6),
  PRIMARY KEY (`id`),
  KEY `idx_staff_bp_staff_month` (`staff_id`, `period_month`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

DROP TABLE IF EXISTS `staff_payrolls`;
CREATE TABLE `staff_payrolls` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `code` VARCHAR(64),
  `period_month` VARCHAR(16),
  `staff_id` BIGINT,
  `staff_name` VARCHAR(255),
  `staff_code` VARCHAR(255),
  `department` VARCHAR(255),
  `role` VARCHAR(64),
  `standard_days` INT NOT NULL,
  `worked_days` DOUBLE NOT NULL,
  `worked_hours` DOUBLE NOT NULL,
  `overtime_hours` DOUBLE NOT NULL,
  `late_count` INT NOT NULL,
  `late_minutes` INT NOT NULL,
  `monthly_sales` BIGINT NOT NULL,
  `sales_target` BIGINT NOT NULL,
  `base_salary_config` BIGINT NOT NULL,
  `prorated_base_salary` BIGINT NOT NULL,
  `overtime_pay` BIGINT NOT NULL,
  `allowance_amount` BIGINT NOT NULL,
  `attendance_bonus` BIGINT NOT NULL,
  `kpi_bonus` BIGINT NOT NULL,
  `commission_amount` BIGINT NOT NULL,
  `manual_bonus` BIGINT NOT NULL,
  `late_penalty` BIGINT NOT NULL,
  `manual_penalty` BIGINT NOT NULL,
  `debt_deduction` BIGINT NOT NULL,
  `net_salary` BIGINT NOT NULL,
  `status` VARCHAR(32),
  `payment_method` VARCHAR(64),
  `paid_at` DATETIME(6),
  `paid_by` VARCHAR(255),
  `note` VARCHAR(1000),
  `created_at` DATETIME(6),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_staff_payrolls_code` (`code`),
  KEY `idx_staff_payrolls_month` (`period_month`, `staff_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Foreign Keys
ALTER TABLE `bundle_product_ids` ADD CONSTRAINT `fk_bundle_product_ids_1` FOREIGN KEY (`bundle_id`) REFERENCES `bundle` (`id`);
ALTER TABLE `lookbook_product_ids` ADD CONSTRAINT `fk_lookbook_product_ids_1` FOREIGN KEY (`lookbook_id`) REFERENCES `lookbook` (`id`);
ALTER TABLE `post_products` ADD CONSTRAINT `fk_post_products_1` FOREIGN KEY (`post_id`) REFERENCES `post` (`id`);
ALTER TABLE `post_tags` ADD CONSTRAINT `fk_post_tags_1` FOREIGN KEY (`post_id`) REFERENCES `post` (`id`);
ALTER TABLE `product` ADD CONSTRAINT `fk_product_1` FOREIGN KEY (`brand_id`) REFERENCES `brand` (`id`);
ALTER TABLE `product_images` ADD CONSTRAINT `fk_product_images_1` FOREIGN KEY (`product_id`) REFERENCES `product` (`id`);
ALTER TABLE `product_specs` ADD CONSTRAINT `fk_product_specs_1` FOREIGN KEY (`product_id`) REFERENCES `product` (`id`);
ALTER TABLE `product_variant` ADD CONSTRAINT `fk_product_variant_1` FOREIGN KEY (`product_id`) REFERENCES `product` (`id`);
ALTER TABLE `shipment_picked` ADD CONSTRAINT `fk_shipment_picked_1` FOREIGN KEY (`shipment_id`) REFERENCES `shipment` (`id`);
ALTER TABLE `user_tags` ADD CONSTRAINT `fk_user_tags_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
ALTER TABLE `watch_alert` ADD CONSTRAINT `fk_watch_alert_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
ALTER TABLE `address` ADD CONSTRAINT `fk_address_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
ALTER TABLE `affiliate` ADD CONSTRAINT `fk_affiliate_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
ALTER TABLE `auction` ADD CONSTRAINT `fk_auction_1` FOREIGN KEY (`winner_id`) REFERENCES `users` (`id`);
ALTER TABLE `auction_images` ADD CONSTRAINT `fk_auction_images_1` FOREIGN KEY (`auction_id`) REFERENCES `auction` (`id`);
ALTER TABLE `auction_proxy_bid` ADD CONSTRAINT `fk_auction_proxy_bid_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
ALTER TABLE `auction_proxy_bid` ADD CONSTRAINT `fk_auction_proxy_bid_2` FOREIGN KEY (`auction_id`) REFERENCES `auction` (`id`);
ALTER TABLE `auction_specs` ADD CONSTRAINT `fk_auction_specs_1` FOREIGN KEY (`auction_id`) REFERENCES `auction` (`id`);
ALTER TABLE `bid` ADD CONSTRAINT `fk_bid_1` FOREIGN KEY (`auction_id`) REFERENCES `auction` (`id`);
ALTER TABLE `bid` ADD CONSTRAINT `fk_bid_2` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
ALTER TABLE `garage_item` ADD CONSTRAINT `fk_garage_item_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
ALTER TABLE `notification` ADD CONSTRAINT `fk_notification_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
ALTER TABLE `orders` ADD CONSTRAINT `fk_orders_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
ALTER TABLE `order_item` ADD CONSTRAINT `fk_order_item_1` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`);
ALTER TABLE `point_tx` ADD CONSTRAINT `fk_point_tx_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
ALTER TABLE `product_subscription` ADD CONSTRAINT `fk_product_subscription_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
ALTER TABLE `question` ADD CONSTRAINT `fk_question_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
ALTER TABLE `return_request` ADD CONSTRAINT `fk_return_request_1` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`);
ALTER TABLE `return_request` ADD CONSTRAINT `fk_return_request_2` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
ALTER TABLE `return_request_images` ADD CONSTRAINT `fk_return_request_images_1` FOREIGN KEY (`return_request_id`) REFERENCES `return_request` (`id`);
ALTER TABLE `review` ADD CONSTRAINT `fk_review_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
ALTER TABLE `review_images` ADD CONSTRAINT `fk_review_images_1` FOREIGN KEY (`review_id`) REFERENCES `review` (`id`);
ALTER TABLE `ticket` ADD CONSTRAINT `fk_ticket_1` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
ALTER TABLE `ticket_message` ADD CONSTRAINT `fk_ticket_message_1` FOREIGN KEY (`ticket_id`) REFERENCES `ticket` (`id`);
ALTER TABLE `ticket_message_attachments` ADD CONSTRAINT `fk_ticket_message_attachments_1` FOREIGN KEY (`ticket_message_id`) REFERENCES `ticket_message` (`id`);
ALTER TABLE `customer_order_timeline` ADD CONSTRAINT `fk_customer_order_timeline_1` FOREIGN KEY (`customer_order_id`) REFERENCES `orders` (`id`);

-- Secondary Performance Indexes
CREATE INDEX `idx_orders_status_created` ON `orders` (`status`, `created_at`);
CREATE INDEX `idx_orders_user` ON `orders` (`user_id`);
CREATE INDEX `idx_order_item_product` ON `order_item` (`product_id`);
CREATE INDEX `idx_product_type_active` ON `product` (`type`, `active`);
CREATE INDEX `idx_notification_user_read` ON `notification` (`user_id`, `read`);
CREATE INDEX `idx_stock_movement_prod` ON `stock_movement` (`product_id`, `created_at`);
CREATE INDEX `idx_audit_created` ON `audit_log` (`created_at`);

SET FOREIGN_KEY_CHECKS = 1;
