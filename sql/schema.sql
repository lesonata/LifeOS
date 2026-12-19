-- =====================================================
-- 模块负责人：成员A（数据库设计 / 建表 / 种子数据）
-- LifeOS 数据库 schema，共 5 张表
-- =====================================================
CREATE DATABASE IF NOT EXISTS lifeos DEFAULT CHARACTER SET utf8mb4;
USE lifeos;

-- 用户表（登录）
CREATE TABLE IF NOT EXISTS user (
  id       INT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(50)  NOT NULL UNIQUE,
  password VARCHAR(100) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 分类表
CREATE TABLE IF NOT EXISTS category (
  id   INT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(50) NOT NULL UNIQUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 订阅表（核心）
CREATE TABLE IF NOT EXISTS subscription (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  name         VARCHAR(100)  NOT NULL,
  category_id  INT           NOT NULL,
  price        DECIMAL(10,2) NOT NULL,
  cycle        VARCHAR(10)   NOT NULL,          -- MONTH / QUARTER / YEAR
  start_date   DATE          NOT NULL,
  next_renewal DATE          NOT NULL,
  end_date     DATE          NULL,               -- 取消/结束日；NULL=长期未取消
  active       TINYINT       DEFAULT 1,
  FOREIGN KEY (category_id) REFERENCES category(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 使用记录表（流水）
CREATE TABLE IF NOT EXISTS usage_record (
  id              INT PRIMARY KEY AUTO_INCREMENT,
  subscription_id INT  NOT NULL,
  use_date        DATE NOT NULL,
  duration        INT  DEFAULT 0,
  FOREIGN KEY (subscription_id) REFERENCES subscription(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 月度实际支出表（手动登记各月实际支出，用于月度/年度统计）
CREATE TABLE IF NOT EXISTS monthly_spend (
  ym     VARCHAR(7) PRIMARY KEY,               -- '2026-11'
  amount DECIMAL(10,2) NOT NULL,
  note   VARCHAR(200)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 种子数据：默认管理员 + 常用分类
INSERT IGNORE INTO user(username, password) VALUES ('admin', '123456');
INSERT IGNORE INTO category(name) VALUES ('影音'), ('音乐'), ('学习'), ('工具'), ('健身');
