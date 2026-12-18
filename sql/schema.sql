-- MySQL 8.0.16+，在空库中执行。统一使用 UTC 存储活动时间。
SET NAMES utf8mb4;
SET time_zone = '+00:00';

CREATE TABLE sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(48) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    role_code ENUM('USER','ADMIN') NOT NULL DEFAULT 'USER',
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE user_profile (
    user_id BIGINT PRIMARY KEY,
    nickname VARCHAR(48) NOT NULL,
    avatar_url VARCHAR(512),
    bio VARCHAR(300),
    preferred_area VARCHAR(64),
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE interest_tag (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(40) NOT NULL UNIQUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE user_tag (
    user_id BIGINT NOT NULL,
    tag_id BIGINT NOT NULL,
    is_public BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (user_id, tag_id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id),
    FOREIGN KEY (tag_id) REFERENCES interest_tag(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 校园当地时间，周一为 1。跨午夜的空闲时间拆成两段。
CREATE TABLE user_availability (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    day_of_week TINYINT NOT NULL CHECK (day_of_week BETWEEN 1 AND 7),
    start_minute SMALLINT NOT NULL,
    end_minute SMALLINT NOT NULL,
    CHECK (start_minute >= 0 AND start_minute < end_minute AND end_minute <= 1440),
    UNIQUE (user_id, day_of_week, start_minute, end_minute),
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
