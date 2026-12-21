-- GreenLoop MySQL 8 schema (optional: the application also creates tables via JPA ddl-auto=update)
CREATE DATABASE IF NOT EXISTS greenloop CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE greenloop;

CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT NOT NULL AUTO_INCREMENT,
  username VARCHAR(32) NOT NULL,
  password VARCHAR(100) NOT NULL,
  nickname VARCHAR(32) NOT NULL,
  phone VARCHAR(20) DEFAULT NULL,
  role VARCHAR(16) NOT NULL DEFAULT 'USER',
  region_code VARCHAR(12) DEFAULT '310000',
  status TINYINT NOT NULL DEFAULT 1,
  avatar_url VARCHAR(255) DEFAULT NULL,
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_username (username),
  KEY idx_user_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS user_address (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  contact_name VARCHAR(32) NOT NULL,
  phone VARCHAR(20) NOT NULL,
  detail VARCHAR(255) NOT NULL,
  is_default TINYINT(1) NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL,
  PRIMARY KEY (id),
  KEY idx_address_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS garbage_category (
  id BIGINT NOT NULL AUTO_INCREMENT,
  code VARCHAR(24) NOT NULL,
  name VARCHAR(32) NOT NULL,
  color VARCHAR(16) NOT NULL,
  points_per_kg DECIMAL(6,2) NOT NULL DEFAULT 0,
  description VARCHAR(255) DEFAULT NULL,
  sort INT NOT NULL DEFAULT 0,
  status INT NOT NULL DEFAULT 1,
  PRIMARY KEY (id),
  UNIQUE KEY uk_category_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS garbage_item (
  id BIGINT NOT NULL AUTO_INCREMENT,
  category_id BIGINT NOT NULL,
  name VARCHAR(64) NOT NULL,
  alias VARCHAR(255) DEFAULT NULL,
  tips VARCHAR(500) DEFAULT NULL,
  status INT NOT NULL DEFAULT 1,
  search_count INT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  PRIMARY KEY (id),
  KEY idx_item_category (category_id),
  KEY idx_item_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS recycle_order (
  id BIGINT NOT NULL AUTO_INCREMENT,
  order_no VARCHAR(32) NOT NULL,
  user_id BIGINT NOT NULL,
  recycler_id BIGINT DEFAULT NULL,
  contact_name VARCHAR(32) NOT NULL,
  contact_phone VARCHAR(20) NOT NULL,
  address_detail VARCHAR(255) NOT NULL,
  region_code VARCHAR(12) NOT NULL,
  appointment_date DATE NOT NULL,
  time_slot VARCHAR(20) NOT NULL,
  status VARCHAR(24) NOT NULL DEFAULT 'PENDING_DISPATCH',
  estimated_weight DECIMAL(8,2) NOT NULL DEFAULT 0,
  actual_weight DECIMAL(8,2) DEFAULT NULL,
  points_awarded INT NOT NULL DEFAULT 0,
  remark VARCHAR(255) DEFAULT NULL,
  cancel_reason VARCHAR(255) DEFAULT NULL,
  accepted_at DATETIME DEFAULT NULL,
  started_at DATETIME DEFAULT NULL,
  completed_at DATETIME DEFAULT NULL,
  cancelled_at DATETIME DEFAULT NULL,
  version INT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL,
  updated_at DATETIME NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_order_no (order_no),
  KEY idx_order_user (user_id),
  KEY idx_order_recycler (recycler_id),
  KEY idx_order_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS recycle_order_item (
  id BIGINT NOT NULL AUTO_INCREMENT,
  order_id BIGINT NOT NULL,
  item_id BIGINT NOT NULL,
  item_name VARCHAR(64) NOT NULL,
  category_name VARCHAR(32) NOT NULL,
  estimated_weight DECIMAL(8,2) NOT NULL,
  actual_weight DECIMAL(8,2) DEFAULT NULL,
  points_per_kg DECIMAL(6,2) NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_order_item_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS order_status_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  order_id BIGINT NOT NULL,
  from_status VARCHAR(24) DEFAULT NULL,
  to_status VARCHAR(24) NOT NULL,
  operator_id BIGINT DEFAULT NULL,
  operator_role VARCHAR(16) DEFAULT NULL,
  remark VARCHAR(255) DEFAULT NULL,
  created_at DATETIME NOT NULL,
  PRIMARY KEY (id),
  KEY idx_status_log_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS message (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  type VARCHAR(24) NOT NULL,
  title VARCHAR(64) NOT NULL,
  content VARCHAR(500) NOT NULL,
  biz_type VARCHAR(24) DEFAULT NULL,
  biz_id BIGINT DEFAULT NULL,
  is_read TINYINT(1) NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL,
  PRIMARY KEY (id),
  KEY idx_message_user (user_id),
  KEY idx_message_read (user_id, is_read)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS points_account (
  user_id BIGINT NOT NULL,
  balance INT NOT NULL DEFAULT 0,
  total_earned INT NOT NULL DEFAULT 0,
  total_spent INT NOT NULL DEFAULT 0,
  version INT NOT NULL DEFAULT 0,
  PRIMARY KEY (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS points_log (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  change_amount INT NOT NULL,
  type VARCHAR(24) NOT NULL,
  event_key VARCHAR(64) NOT NULL,
  balance_after INT NOT NULL,
  biz_id BIGINT DEFAULT NULL,
  remark VARCHAR(255) DEFAULT NULL,
  created_at DATETIME NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_points_event (user_id, event_key),
  KEY idx_points_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS mall_product (
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(64) NOT NULL,
  description VARCHAR(500) DEFAULT NULL,
  points_price INT NOT NULL,
  stock INT NOT NULL DEFAULT 0,
  status INT NOT NULL DEFAULT 1,
  image_url VARCHAR(255) DEFAULT NULL,
  sort INT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS mall_order (
  id BIGINT NOT NULL AUTO_INCREMENT,
  order_no VARCHAR(32) NOT NULL,
  user_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  product_name VARCHAR(64) NOT NULL,
  points_cost INT NOT NULL,
  quantity INT NOT NULL,
  status VARCHAR(24) NOT NULL DEFAULT 'CREATED',
  receiver_name VARCHAR(32) NOT NULL,
  receiver_phone VARCHAR(20) NOT NULL,
  address_detail VARCHAR(255) NOT NULL,
  created_at DATETIME NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mall_order_no (order_no),
  KEY idx_mall_order_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
