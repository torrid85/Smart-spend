import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import com.google.gson.Gson; // Assuming you use Gson for JSON parsing/generation

/**
 * Handles user authentication: Login and Signup.
 * Mapped to '/api/login' and '/api/signup' via the 'urlPatterns' annotation.
 */
@WebServlet(name = "AuthServlet", urlPatterns = {"/api/login", "/api/signup"})
public class AuthServlet extends HttpServlet {

    private final UserDAO userDAO = new UserDAO();
    private final Gson gson = new Gson(); // JSON utility

    // Utility for cross-origin resource sharing (CORS) - CRITICAL for development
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
    
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        setCorsHeaders(response);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        // Determine which action to perform based on the URL path
        String path = request.getPathInfo();
        if (path == null) path = request.getServletPath();

        try {
            // Read incoming JSON body
            UserCredentials credentials = gson.fromJson(request.getReader(), UserCredentials.class);

            if (path.equals("/api/signup")) {
                handleSignup(credentials, response);
            } else if (path.equals("/api/login")) {
                handleLogin(credentials, response);
            } else {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                response.getWriter().write(gson.toJson(new ApiResponse("API endpoint not found.")));
            }
        } catch (Exception e) {
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write(gson.toJson(new ApiResponse("Server error: " + e.getMessage())));
            e.printStackTrace();
        }
    }

    private void handleSignup(UserCredentials creds, HttpServletResponse response) throws IOException {
        // Validation check (basic)
        if (creds.getName() == null || creds.getEmail() == null || creds.getPassword() == null) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write(gson.toJson(new ApiResponse("Missing required fields.")));
            return;
        }

        if (userDAO.registerUser(creds.getName(), creds.getEmail(), creds.getPassword())) {
            response.setStatus(HttpServletResponse.SC_CREATED);
            response.getWriter().write(gson.toJson(new ApiResponse("User registered successfully.")));
        } else {
            response.setStatus(HttpServletResponse.SC_CONFLICT); // 409 Conflict
            response.getWriter().write(gson.toJson(new ApiResponse("Email already exists or registration failed.")));
        }
    }

    private void handleLogin(UserCredentials creds, HttpServletResponse response) throws IOException {
        User user = userDAO.authenticateUser(creds.getEmail(), creds.getPassword());

        if (user != null) {
            // In a real application, you would generate a JWT here.
            // For this example, we mock the token creation.
            String mockToken = "mock-jwt-" + user.getId() + "-" + System.currentTimeMillis();
            
            // Create a simple response object containing necessary user data
            LoginResponse loginRes = new LoginResponse(mockToken, user.getName(), user.getBalance());

            response.setStatus(HttpServletResponse.SC_OK);
            response.getWriter().write(gson.toJson(loginRes));

        } else {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED); // 401 Unauthorized
            response.getWriter().write(gson.toJson(new ApiResponse("Invalid email or password.")));
        }
    }
}

// Helper classes for GSON processing
class UserCredentials {
    private String name;
    private String email;
    private String password;

    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPassword() { return password; }
}

class LoginResponse {
    private String token;
    private String name;
    private double balance;

    public LoginResponse(String token, String name, double balance) {
        this.token = token;
        this.name = name;
        this.balance = balance;
    }
}

class ApiResponse {
    private String message;

    public ApiResponse(String message) {
        this.message = message;
    }
}
