CREATE DATABASE IF NOT EXISTS restaurant_ordering
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE restaurant_ordering;

CREATE TABLE IF NOT EXISTS menu_categories (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(80) NOT NULL,
  description VARCHAR(240),
  sort_order INT NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_menu_categories_name (name)
);

CREATE TABLE IF NOT EXISTS menu_items (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(120) NOT NULL,
  description VARCHAR(500),
  price DECIMAL(12,2) NOT NULL,
  image_url VARCHAR(500),
  available BIT NOT NULL DEFAULT b'1',
  category_id BIGINT NOT NULL,
  PRIMARY KEY (id),
  KEY idx_menu_item_category (category_id),
  CONSTRAINT fk_menu_items_category FOREIGN KEY (category_id) REFERENCES menu_categories (id)
);

CREATE TABLE IF NOT EXISTS staff_accounts (
  id BIGINT NOT NULL AUTO_INCREMENT,
  username VARCHAR(60) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  role VARCHAR(24) NOT NULL,
  enabled BIT NOT NULL DEFAULT b'1',
  PRIMARY KEY (id),
  UNIQUE KEY uk_staff_accounts_username (username)
);

CREATE TABLE IF NOT EXISTS customer_orders (
  id BIGINT NOT NULL AUTO_INCREMENT,
  tracking_code VARCHAR(12) NOT NULL,
  table_number INT NOT NULL,
  customer_name VARCHAR(100),
  status VARCHAR(24) NOT NULL,
  total_amount DECIMAL(12,2) NOT NULL,
  payment_method VARCHAR(16),
  paid_at TIMESTAMP(6),
  created_at TIMESTAMP(6) NOT NULL,
  updated_at TIMESTAMP(6) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_customer_orders_tracking_code (tracking_code),
  KEY idx_orders_status_created (status, created_at),
  KEY idx_orders_paid_at (paid_at)
);

CREATE TABLE IF NOT EXISTS order_items (
  id BIGINT NOT NULL AUTO_INCREMENT,
  order_id BIGINT NOT NULL,
  menu_item_id BIGINT NOT NULL,
  item_name VARCHAR(120) NOT NULL,
  unit_price DECIMAL(12,2) NOT NULL,
  quantity INT NOT NULL,
  status VARCHAR(24) NOT NULL,
  PRIMARY KEY (id),
  KEY idx_order_items_order (order_id),
  CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES customer_orders (id),
  CONSTRAINT fk_order_items_menu_item FOREIGN KEY (menu_item_id) REFERENCES menu_items (id)
);
