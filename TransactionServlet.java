import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import com.google.gson.Gson;

/**
 * Handles financial operations: Adding money and making transactions.
 * Mapped to '/api/addMoney' and '/api/makeTransaction'.
 */
@WebServlet(name = "TransactionServlet", urlPatterns = {"/api/addMoney", "/api/makeTransaction"})
public class TransactionServlet extends HttpServlet {

    private final UserDAO userDAO = new UserDAO();
    private final Gson gson = new Gson();

    // Utility for CORS (Same as in AuthServlet)
    private void setCorsHeaders(HttpServletResponse response) {
        response.setHeader("Access-Control-Allow-Origin", "*"); 
        response.setHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        response.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");
    }
    
    // Handle OPTIONS requests for CORS pre-flight
    @Override
    protected void doOptions(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        setCorsHeaders(resp);
        resp.setStatus(HttpServletResponse.SC_OK);
    }
    
    // Helper function to extract user ID from the Mock JWT token
    // In production, this would involve JWT validation and parsing.
    private int getUserIdFromToken(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer mock-jwt-")) {
            try {
                // Token format: "mock-jwt-ID-TIMESTAMP"
                String[] parts = authHeader.split("-");
                return Integer.parseInt(parts[2]);
            } catch (Exception e) {
                return -1; // Invalid token format
            }
        }
        return -1; // No authorization header
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        setCorsHeaders(response);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        int userId = getUserIdFromToken(request);
        if (userId == -1) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write(gson.toJson(new ApiResponse("Unauthorized: Invalid or missing token.")));
            return;
        }

        String path = request.getPathInfo();
        if (path == null) path = request.getServletPath();

        try {
            TransactionRequest txRequest = gson.fromJson(request.getReader(), TransactionRequest.class);
            double amount = txRequest.getAmount();

            if (amount <= 0) {
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                response.getWriter().write(gson.toJson(new ApiResponse("Amount must be greater than zero.")));
                return;
            }

            if (path.equals("/api/addMoney")) {
                // Add money (Credit) - positive amount is sent to DAO
                handleCredit(userId, amount, response);
            } else if (path.equals("/api/makeTransaction")) {
                // Make transaction (Debit) - negative amount is sent to DAO
                handleDebit(userId, amount, txRequest.getCategory(), txRequest.getDescription(), response);
            }

        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(gson.toJson(new ApiResponse("Server error: " + e.getMessage())));
            e.printStackTrace();
        }
    }

    private void handleCredit(int userId, double amount, HttpServletResponse response) throws IOException {
        // Since this is a credit, the amount passed to the DAO is positive.
        if (userDAO.updateBalanceAndLogTransaction(userId, amount, "Credit", "Added via Wallet")) {
             // Retrieve new balance (Ideally the DAO would return this, but we'll fetch it again for simplicity)
            User updatedUser = userDAO.authenticateUser(null, null); // Dummy auth call to get user data after transaction
            if (updatedUser != null) {
                response.setStatus(HttpServletResponse.SC_OK);
                response.getWriter().write(gson.toJson(new TransactionResponse("Money added successfully.", updatedUser.getBalance())));
            } else {
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                response.getWriter().write(gson.toJson(new ApiResponse("Failed to fetch updated balance.")));
            }
        } else {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(gson.toJson(new ApiResponse("Failed to process credit.")));
        }
    }

    private void handleDebit(int userId, double amount, String category, String description, HttpServletResponse response) throws IOException {
        // Pre-check balance (a more robust check should happen inside the transactional block in DAO)
        User currentUser = userDAO.authenticateUser(null, null); // Get current balance
        if (currentUser == null || currentUser.getBalance() < amount) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write(gson.toJson(new ApiResponse("Insufficient balance for transaction.")));
            return;
        }
        
        // Convert to negative for debit
        double debitAmount = -amount; 
        
        if (userDAO.updateBalanceAndLogTransaction(userId, debitAmount, category, description)) {
            // Retrieve new balance
            User updatedUser = userDAO.authenticateUser(null, null); 
            if (updatedUser != null) {
                response.setStatus(HttpServletResponse.SC_OK);
                response.getWriter().write(gson.toJson(new TransactionResponse("Transaction successful.", updatedUser.getBalance())));
            } else {
                response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                response.getWriter().write(gson.toJson(new ApiResponse("Failed to fetch updated balance after transaction.")));
            }
        } else {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(gson.toJson(new ApiResponse("Failed to process transaction.")));
        }
    }
}

// Helper classes for GSON processing
class TransactionRequest {
    private double amount;
    private String category;
    private String description;

    public double getAmount() { return amount; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
}

class TransactionResponse {
    private String message;
    private double newBalance;

    public TransactionResponse(String message, double newBalance) {
        this.message = message;
        this.newBalance = newBalance;
    }
}
