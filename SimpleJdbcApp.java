package com.smartspend.demo;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * A simple, standalone Java application demonstrating a direct JDBC connection 
 * to a MySQL database (no Servlets or Tomcat required).
 * * NOTE: To run this locally, you must have the 'mysql-connector-java' JAR 
 * file included in your project's classpath (or configured via Maven/Gradle).
 */
public class SimpleJdbcApp {

    // --- Configuration ---
    // IMPORTANT: Replace 'smartspend_db' with your actual database name if different.
    private static final String DB_URL = "jdbc:mysql://localhost:3306/smartspend_db?useSSL=false&serverTimezone=UTC";
    private static final String USER = "root"; // Default WAMP/MAMP user
    private static final String PASS = "";    // Default WAMP/MAMP password (often blank)

    private static final String TABLE_NAME = "simple_wallet_data";

    public static void main(String[] args) {
        // Step 1: Attempt to establish the connection
        try (Connection connection = DriverManager.getConnection(DB_URL, USER, PASS)) {

            System.out.println("✅ Connection successful! Database setup confirmed.");
            
            // Step 2: Prepare the database structure
            setupDatabase(connection);
            
            // Step 3: Execute INSERT operation
            insertData(connection, "Alice Johnson", 150.75);
            insertData(connection, "Bob Williams", 25.50);

            // Step 4: Execute SELECT operation
            readData(connection);
            
        } catch (SQLException e) {
            System.err.println("❌ Database connection or operation failed!");
            System.err.println("Check if your MySQL server is running and the credentials are correct.");
            e.printStackTrace();
        }
    }

    /**
     * Helper function to create the sample table if it doesn't exist.
     * @param conn The active database connection.
     * @throws SQLException 
     */
    private static void setupDatabase(Connection conn) throws SQLException {
        String sql = "CREATE TABLE IF NOT EXISTS " + TABLE_NAME + " (" +
                     "id INT AUTO_INCREMENT PRIMARY KEY," +
                     "username VARCHAR(100) NOT NULL," +
                     "balance DECIMAL(10, 2) NOT NULL" +
                     ")";
        try (Statement statement = conn.createStatement()) {
            statement.execute(sql);
            System.out.println("Table '" + TABLE_NAME + "' is ready.");
        }
    }

    /**
     * Executes a parameterized INSERT statement using PreparedStatement.
     * @param conn The active database connection.
     * @param name The user's name.
     * @param balance The user's balance.
     * @throws SQLException 
     */
    private static void insertData(Connection conn, String name, double balance) throws SQLException {
        String sql = "INSERT INTO " + TABLE_NAME + " (username, balance) VALUES (?, ?)";
        
        // Using try-with-resources ensures the PreparedStatement is automatically closed
        try (PreparedStatement preparedStatement = conn.prepareStatement(sql)) {
            preparedStatement.setString(1, name);
            preparedStatement.setDouble(2, balance);
            
            int rowsAffected = preparedStatement.executeUpdate();
            System.out.println("Inserted " + rowsAffected + " record for " + name);
        }
    }

    /**
     * Executes a SELECT statement and prints the results.
     * @param conn The active database connection.
     * @throws SQLException 
     */
    private static void readData(Connection conn) throws SQLException {
        String sql = "SELECT id, username, balance FROM " + TABLE_NAME;
        
        // Using try-with-resources ensures the Statement and ResultSet are automatically closed
        try (Statement statement = conn.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            
            System.out.println("\n--- All Wallet Data ---");
            while (resultSet.next()) {
                int id = resultSet.getInt("id");
                String name = resultSet.getString("username");
                double balance = resultSet.getDouble("balance");
                
                System.out.printf("ID: %d, Name: %s, Balance: $%.2f%n", id, name, balance);
            }
            System.out.println("-----------------------");
        }
    }
}
