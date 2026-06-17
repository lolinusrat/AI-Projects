CREATE TABLE IF NOT EXISTS users (
    id       BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(255),
    email    VARCHAR(255),
    password VARCHAR(255),
    role     VARCHAR(64)
);

INSERT INTO users (username, email, password, role)
VALUES ('alice', 'alice@example.com', 'password1', 'USER');
