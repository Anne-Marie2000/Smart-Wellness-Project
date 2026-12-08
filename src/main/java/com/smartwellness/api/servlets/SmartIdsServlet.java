package com.smartwellness.api.servlets;

import com.smartwellness.api.AppContext;
import com.smartwellness.api.util.JsonUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.json.JSONObject;

import java.io.IOException;

public class SmartIdsServlet extends ApiServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (login(req, resp, "smart_wellness_admin") == null) return;
        if (segments(req).length != 0) {
            JsonUtil.error(resp, 404, "Not found");
            return;
        }
        try {
            JsonUtil.send(resp, 200, new JSONObject().put("companies", AppContext.smartIdExpiry().expiryByCompany()));
        } catch (Exception e) {
            fail(resp, e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (login(req, resp, "smart_wellness_admin") == null) return;
        String[] path = segments(req);
        if (path.length != 2 || !"renew".equals(path[1])) {
            JsonUtil.error(resp, 404, "Not found");
            return;
        }
        try {
            int companyId = parseId(path[0]);
            if (companyId <= 0) throw new IllegalArgumentException("Enter a valid company ID.");
            int renewed = AppContext.smartIdExpiry().renewCompany(companyId);
            if (renewed == 0) {
                JsonUtil.error(resp, 404, "No Smart IDs found for this company.");
                return;
            }
            JsonUtil.send(resp, 200, new JSONObject().put("renewed", renewed));
        } catch (Exception e) {
            fail(resp, e);
        }
    }
}
