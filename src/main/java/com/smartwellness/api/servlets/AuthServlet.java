package com.smartwellness.api.servlets;

import com.smartwellness.api.AppContext;
import com.smartwellness.api.services.AuthService;
import com.smartwellness.api.util.RequestAuth;
import org.json.JSONObject;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.*;

// Handles /auth/register, /auth/register-company, /auth/login, /auth/forgot-smart-id and /auth/me. This is the
// example of how a service class gets wired up to an actual HTTP
// endpoint - the other servlets follow the same pattern.
@WebServlet("/auth/*")
public class AuthServlet extends HttpServlet {
    private AuthService authService;

    // Tomcat creates this servlet itself, so it can't pass the service in
    // through a constructor. We get the shared AuthService here instead.
    @Override
    public void init() {
        authService = AppContext.auth();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json");
        String path = req.getPathInfo(); // "/register", "/register-company", "/forgot-smart-id" or "/login"

        JSONObject body = readJsonBody(req);

        try {
            String token;
            if ("/register".equals(path)) {
                token = authService.register(
                    body.getString("email"),
                    body.getString("password"),
                    body.getString("full_name"),
                    body.getString("smart_id_code")
                );
            } else if ("/register-company".equals(path)) {
                // Create Company Account page - sends back the token AND the new Smart ID
                JSONObject result = authService.registerCompany(
                    body.getString("company_name"),
                    body.getString("industry"),
                    body.getString("company_size"),
                    body.getInt("employee_count"),
                    body.getString("full_name"),
                    body.getString("job_title"),
                    body.getString("email"),
                    body.getString("phone_number"),
                    body.getString("password")
                );
                resp.setStatus(201);
                resp.getWriter().write(result.toString());
                return;
            } else if ("/forgot-smart-id".equals(path)) {
                // Forgot Smart ID page - sends back {"smart_id": "..."}
                String smartId = authService.findSmartId(body.getString("email"), body.getString("password"));
                resp.setStatus(200);
                resp.getWriter().write(new JSONObject().put("smart_id", smartId).toString());
                return;
            } else if ("/login".equals(path)) {
                // Step 1: check the email, Smart ID and password
                token = authService.login(
                    body.getString("email"),
                    body.optString("smart_id", ""), 
                    body.getString("password")
                );

                // Step 2 (Sprint 3): if two-factor sign-in is on, don't sign them in yet.
                // Send a 6-digit code and give the browser a challenge id instead of the token.
                int userId = authService.verifyToken(token).get("userId", Integer.class);
                if (AppContext.twoFactor().isRequired(userId)) {
                    String challengeId = AppContext.twoFactor().startChallenge(userId);
                    resp.setStatus(200);
                    resp.getWriter().write(new JSONObject()
                        .put("two_factor_required", true)
                        .put("challenge_id", challengeId)
                        .put("message", "We sent you a 6-digit code. Type it in to finish signing in.")
                        .toString());
                    return;
                }

                recordLogin(token); // Sprint 3: for the system analytics
            } else {
                resp.setStatus(404);
                return;
            }

            resp.setStatus("/login".equals(path) ? 200 : 201);
            resp.getWriter().write(new JSONObject().put("token", token).toString());

        } catch (AuthService.AuthException e) {
            // these are "expected" errors, like a wrong password, so we send back a 400 with a message instead of crashing
            resp.setStatus(400);
            resp.getWriter().write(new JSONObject().put("error", e.getMessage()).toString());
        } catch (Exception e) {
            resp.setStatus(500);
            resp.getWriter().write(new JSONObject().put("error", "Something went wrong").toString());
        }
    }

    // GET /api/auth/me - the signed-in person's name and company (for the dashboards)
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        if (!"/me".equals(req.getPathInfo())) {
            resp.setStatus(404);
            return;
        }
        try {
            RequestAuth auth = RequestAuth.from(req); // checks the login token
            resp.getWriter().write(authService.getProfile(auth.userId).toString());
        } catch (AuthService.AuthException e) {
            resp.setStatus(401);
            resp.getWriter().write(new JSONObject().put("error", e.getMessage()).toString());
        } catch (Exception e) {
            resp.setStatus(500);
            resp.getWriter().write(new JSONObject().put("error", "Something went wrong").toString());
        }
    }

    // Sprint 3: save a "login" row for the system analytics (story #14).
    // If saving fails we only print it - a broken log should never stop someone signing in.
    private void recordLogin(String token) {
        try {
            int userId = authService.verifyToken(token).get("userId", Integer.class);
            AppContext.usage().record(userId, "login");
        } catch (Exception e) {
            System.out.println("Could not record login: " + e.getMessage());
        }
    }

    private JSONObject readJsonBody(HttpServletRequest req) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = req.getReader()) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return new JSONObject(sb.toString());
    }
}
