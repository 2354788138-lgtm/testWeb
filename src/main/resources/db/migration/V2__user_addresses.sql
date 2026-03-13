CREATE TABLE IF NOT EXISTS user_addresses (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    receiver_name VARCHAR(64) NOT NULL,
    receiver_phone VARCHAR(32) NOT NULL,
    province VARCHAR(64) NOT NULL,
    city VARCHAR(64) NOT NULL,
    detail_address VARCHAR(255) NOT NULL,
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_user_address_user FOREIGN KEY (user_id) REFERENCES users (id)
);

INSERT INTO user_addresses (user_id, receiver_name, receiver_phone, province, city, detail_address, is_default)
SELECT u.id, '测试用户', '13800000001', '上海市', '上海市', '浦东新区测试路 88 号', TRUE
FROM users u
WHERE u.username = 'buyer01'
  AND NOT EXISTS (
      SELECT 1 FROM user_addresses ua WHERE ua.user_id = u.id
  );
