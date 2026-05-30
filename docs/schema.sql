-- waybill-tracker MySQL 8 建表脚本
-- 字符集建议 utf8mb4；列名与 Spring Boot 默认命名策略（驼峰 → 下划线）一致

USE waybill;

-- 管理员
CREATE TABLE IF NOT EXISTS admin_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    username    VARCHAR(50)  NOT NULL,
    password    VARCHAR(200) NOT NULL COMMENT 'BCrypt 密文',
    created_at  DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_admin_user_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 运单
CREATE TABLE IF NOT EXISTS waybill (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    tracking_no     VARCHAR(64)  NOT NULL COMMENT '运单号',
    sender_name     VARCHAR(100) NOT NULL,
    sender_phone    VARCHAR(20)  NOT NULL,
    receiver_name   VARCHAR(100) NOT NULL,
    receiver_phone  VARCHAR(20)  NOT NULL,
    origin          VARCHAR(200) NOT NULL COMMENT '始发地',
    destination     VARCHAR(200) NOT NULL COMMENT '目的地',
    status          VARCHAR(20)  NOT NULL COMMENT 'PICKED_UP / IN_TRANSIT / DELIVERED',
    created_at      DATETIME(6)  NOT NULL,
    updated_at      DATETIME(6)  NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_waybill_tracking_no (tracking_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 物流轨迹节点
CREATE TABLE IF NOT EXISTS tracking_node (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    waybill_id  BIGINT       NOT NULL,
    event_time  DATETIME(6)  NOT NULL,
    location    VARCHAR(200) NOT NULL,
    remark      VARCHAR(500) NULL,
    PRIMARY KEY (id),
    KEY idx_tracking_node_waybill_id (waybill_id),
    CONSTRAINT fk_tracking_node_waybill
        FOREIGN KEY (waybill_id) REFERENCES waybill (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
