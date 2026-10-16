-- --------------------------------------------------------
-- Smart Spend Wallet Database Schema
-- Run this script in your MySQL/PostgreSQL client to set up the tables.
-- --------------------------------------------------------

-- Table for User information
CREATE TABLE users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL, -- Store securely hashed passwords
    balance DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Table for Transaction history
CREATE TABLE transactions (
    transaction_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    category VARCHAR(50) NOT NULL, -- e.g., 'Food', 'Credit', 'Shopping'
    description VARCHAR(255),
    transaction_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- Example Data (Optional)
INSERT INTO users (name, email, password_hash, balance) VALUES
('John Doe', 'test@example.com', 'hashed_password_placeholder', 1500.50); -- Replace 'hashed_password_placeholder' with a real hash in production
