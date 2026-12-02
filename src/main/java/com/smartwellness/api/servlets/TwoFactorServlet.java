package com.smartwellness.api.servlets;

import com.smartwellness.api.AppContext;
import com.smartwellness.api.services.AuthService;
import com.smartwellness.api.services.TwoFactorService;
import com.smartwellness.api.util.JsonUtil;
import com.smartwellness.api.util.RequestAuth;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.json.JSONObject;

import java.io.IOException;
import java.sql.SQLException;

public class TwoFactorServlet extends ApiServlet {
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!"/verify".equals(req.getPathInfo())) {
            JsonUtil.error(resp, 404, "Not found");
            return;
        }
        if (!TwoFactorService.TWO_FACTOR_ON) {
            JsonUtil.error(resp, 409, "Two-factor sign-in is unavailable.");
            return;
        }

        try {
            JSONObject body = JsonUtil.readBody(req);
            String challengeId = body.optString("challenge_id", "");
            String code = body.optString("code", "").trim();
            if (challengeId.isBlank() || !code.matches("[0-9]{6}")) {
                throw new IllegalArgumentException("Enter the six-digit code from your sign-in.");
            }

            int userId = AppContext.twoFactor().checkCode(challengeId, code);
            String token = AppContext.auth().tokenForUser(userId);
            try {
                AppContext.usage().record(userId, "login");
            } catch (SQLException e) {
                log("Could not record login", e);
            }
            JsonUtil.send(resp, 200, new JSONObject().put("token", token));
        } catch (AuthService.AuthException e) {
            JsonUtil.error(resp, 401, e.getMessage());
        } catch (Exception e) {
            fail(resp, e);
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        settings(req, resp, false);
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        settings(req, resp, true);
    }

    private void settings(HttpServletRequest req, HttpServletResponse resp, boolean update) throws IOException {
        if (!"/settings".equals(req.getPathInfo())) {
            JsonUtil.error(resp, 404, "Not found");
            return;
        }

        RequestAuth auth = login(req, resp, "company_admin");
        if (auth == null) return;

        boolean available = TwoFactorService.TWO_FACTOR_ON;
        try {
            if (update) {
                if (!available) {
                    JsonUtil.error(resp, 409, "Two-factor sign-in is unavailable.");
                    return;
                }
                Object enabled = JsonUtil.readBody(req).opt("enabled");
                if (!(enabled instanceof Boolean value)) {
                    throw new IllegalArgumentException("Choose whether to enable two-factor sign-in.");
                }
                AppContext.twoFactor().setEnabledForCompany(auth.companyId, value);
            }
            JsonUtil.send(resp, 200, new JSONObject()
                    .put("available", available)
                    .put("enabled", available && AppContext.twoFactor().isEnabledForCompany(auth.companyId)));
        } catch (Exception e) {
            fail(resp, e);
        }
    }
}
