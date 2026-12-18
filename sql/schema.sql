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

CREATE TABLE activity_category (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(32) NOT NULL UNIQUE,
    sort_order INT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE activity (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    owner_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    title VARCHAR(100) NOT NULL,
    description TEXT NOT NULL,
    cover_url VARCHAR(512),
    area VARCHAR(64) NOT NULL,
    location VARCHAR(160) NOT NULL,
    signup_deadline DATETIME NOT NULL,
    starts_at DATETIME NOT NULL,
    ends_at DATETIME NOT NULL,
    capacity INT NOT NULL COMMENT '不含发起人',
    joined_count INT NOT NULL DEFAULT 0,
    join_mode ENUM('REVIEW','DIRECT') NOT NULL DEFAULT 'REVIEW',
    status ENUM('PUBLISHED','CANCELLED','REMOVED') NOT NULL DEFAULT 'PUBLISHED',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (signup_deadline <= starts_at AND starts_at < ends_at),
    CHECK (capacity > 0 AND joined_count BETWEEN 0 AND capacity),
    INDEX idx_feed (status, starts_at, id),
    INDEX idx_category_feed (category_id, status, starts_at, id),
    INDEX idx_owner (owner_id, created_at),
    FOREIGN KEY (owner_id) REFERENCES sys_user(id),
    FOREIGN KEY (category_id) REFERENCES activity_category(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE activity_tag (
    activity_id BIGINT NOT NULL,
    tag_id BIGINT NOT NULL,
    PRIMARY KEY (activity_id, tag_id),
    INDEX idx_tag_activity (tag_id, activity_id),
    FOREIGN KEY (activity_id) REFERENCES activity(id),
    FOREIGN KEY (tag_id) REFERENCES interest_tag(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE activity_application (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    activity_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    note VARCHAR(300),
    status ENUM('PENDING','APPROVED','REJECTED','WITHDRAWN','LEFT','CANCELLED') NOT NULL DEFAULT 'PENDING',
    applied_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE (activity_id, user_id),
    INDEX idx_queue (activity_id, status, applied_at),
    INDEX idx_mine (user_id, status, applied_at),
    FOREIGN KEY (activity_id) REFERENCES activity(id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 只记录成功入组者。重新加入时复用原行并清空 left_at。
CREATE TABLE activity_member (
    activity_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    joined_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    left_at DATETIME,
    PRIMARY KEY (activity_id, user_id),
    INDEX idx_participation (user_id, left_at, activity_id),
    FOREIGN KEY (activity_id, user_id) REFERENCES activity_application(activity_id, user_id),
    CHECK (left_at IS NULL OR left_at >= joined_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE activity_favorite (
    activity_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (activity_id, user_id),
    INDEX idx_favorites (user_id, created_at),
    FOREIGN KEY (activity_id) REFERENCES activity(id),
    FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE activity_comment (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    activity_id BIGINT NOT NULL,
    author_id BIGINT NOT NULL,
    body VARCHAR(500) NOT NULL,
    hidden BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_thread (activity_id, created_at, id),
    FOREIGN KEY (activity_id) REFERENCES activity(id),
    FOREIGN KEY (author_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE activity_review (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    activity_id BIGINT NOT NULL,
    reviewer_id BIGINT NOT NULL,
    recipient_id BIGINT NOT NULL,
    rating TINYINT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    body VARCHAR(300),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (activity_id, reviewer_id, recipient_id),
    CHECK (reviewer_id <> recipient_id),
    FOREIGN KEY (activity_id) REFERENCES activity(id),
    FOREIGN KEY (reviewer_id) REFERENCES sys_user(id),
    FOREIGN KEY (recipient_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE sys_message (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    recipient_id BIGINT NOT NULL,
    activity_id BIGINT,
    subject VARCHAR(100) NOT NULL,
    body VARCHAR(500) NOT NULL,
    read_at DATETIME,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_inbox (recipient_id, read_at, created_at),
    FOREIGN KEY (recipient_id) REFERENCES sys_user(id),
    FOREIGN KEY (activity_id) REFERENCES activity(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE sys_report (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    activity_id BIGINT NOT NULL,
    reporter_id BIGINT NOT NULL,
    reason VARCHAR(500) NOT NULL,
    status ENUM('OPEN','UPHELD','DISMISSED') NOT NULL DEFAULT 'OPEN',
    handler_id BIGINT,
    resolution VARCHAR(500),
    handled_at DATETIME,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_moderation (status, created_at),
    CHECK ((status = 'OPEN' AND handler_id IS NULL AND handled_at IS NULL AND resolution IS NULL)
        OR (status <> 'OPEN' AND handler_id IS NOT NULL AND handled_at IS NOT NULL
            AND resolution IS NOT NULL AND CHAR_LENGTH(TRIM(resolution)) > 0)),
    FOREIGN KEY (activity_id) REFERENCES activity(id),
    FOREIGN KEY (reporter_id) REFERENCES sys_user(id),
    FOREIGN KEY (handler_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
