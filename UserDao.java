import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

// NOTE: In a real application, replace this mock utility with a library like BCrypt for secure hashing.
class PasswordUtil {
    public static String hashPassword(String password) {
        // Placeholder: Use a real secure hashing algorithm (e.g., BCrypt) in production.
        return java.util.Base64.getEncoder().encodeToString(password.getBytes());
    }
    public static boolean checkPassword(String plainPassword, String storedHash) {
        String inputHash = java.util.Base64.getEncoder().encodeToString(plainPassword.getBytes());
        return inputHash.equals(storedHash);
    }
}

/**
 * Data Access Object (DAO) for handling all user and balance related SQL operations.
 * It uses JDBC to interact with the database.
 */
public class UserDao {
    // JDBC connection details (UPDATED for typical WAMP configuration)
    private static final String JDBC_URL = "jdbc:mysql://localhost:3306/smart_spend_db";
    // NOTE: WAMP often uses 'root' with an empty password by default.
    private static final String DB_USER = "root"; 
    private static final String DB_PASSWORD = ""; 
    
    // Utility method to get a connection
    private Connection getConnection() throws SQLException {
        try {
            // Load the JDBC driver dynamically
            Class.forName("com.mysql.cj.jdbc.Driver"); 
        } catch (ClassNotFoundException e) {
            System.err.println("JDBC Driver not found.");
            e.printStackTrace();
            throw new SQLException("JDBC Driver not found.", e);
        }
        return java.sql.DriverManager.getConnection(JDBC_URL, DB_USER, DB_PASSWORD);
    }

    /**
     * Registers a new user.
     * @return true if registration is successful, false otherwise (e.g., email already exists).
     */
    public boolean registerUser(String name, String email, String password) {
        String sql = "INSERT INTO users (name, email, password_hash) VALUES (?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            String hashedPassword = PasswordUtil.hashPassword(password);
            stmt.setString(1, name);
            stmt.setString(2, email);
            stmt.setString(3, hashedPassword);
            
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            // Log the exception (e.g., duplicate email will cause an exception)
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Authenticates a user.
     * @return User object with id, name, and balance if successful, null otherwise.
     */
    public User authenticateUser(String email, String password) {
        String sql = "SELECT user_id, name, password_hash, balance FROM users WHERE email = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String storedHash = rs.getString("password_hash");
                    if (PasswordUtil.checkPassword(password, storedHash)) {
                        return new User(
                            rs.getInt("user_id"),
                            rs.getString("name"),
                            rs.getDouble("balance")
                        );
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Updates the user's balance and logs a transaction.
     * This method is critical and should be transactional in a production environment.
     */
    public boolean updateBalanceAndLogTransaction(int userId, double amount, String category, String description) {
        String updateBalanceSql = "UPDATE users SET balance = balance + ? WHERE user_id = ?";
        String logTransactionSql = "INSERT INTO transactions (user_id, amount, category, description) VALUES (?, ?, ?, ?)";
        
        Connection conn = null;
        try {
            conn = getConnection();
            conn.setAutoCommit(false); // Start transaction

            // 1. Update Balance
            try (PreparedStatement updateStmt = conn.prepareStatement(updateBalanceSql)) {
                updateStmt.setDouble(1, amount);
                updateStmt.setInt(2, userId);
                updateStmt.executeUpdate();
            }

            // 2. Log Transaction
            try (PreparedStatement logStmt = conn.prepareStatement(logTransactionSql)) {
                logStmt.setInt(1, userId);
                logStmt.setDouble(2, amount);
                logStmt.setString(3, category);
                logStmt.setString(4, description);
                logStmt.executeUpdate();
            }

            conn.commit(); // Commit transaction
            return true;

        } catch (SQLException e) {
            e.printStackTrace();
            if (conn != null) {
                try {
                    conn.rollback(); // Rollback on error
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }
            return false;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }
        }
    }
}

/** Simple class representing a user entity for transfer between layers. */
class User {
    private int id;
    private String name;
    private double balance;

    public User(int id, String name, double balance) {
        this.id = id;
        this.name = name;
        this.balance = balance;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public double getBalance() { return balance; }
}
