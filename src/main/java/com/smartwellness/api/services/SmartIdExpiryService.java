package com.smartwellness.api.services;

import com.smartwellness.api.database.Database;
import com.smartwellness.api.util.EmailSender;
import org.json.JSONArray;
import org.json.JSONObject;

import java.sql.*;
import java.time.format.DateTimeFormatter;

/*
 * Smart ID expiry (client request):
 *   - Every Smart ID expires 12 months after it is created
 *     (the database sets this - see Database.setUpSmartIdExpiry()).
 *   - 30 days before a company's Smart IDs expire, ONE email goes to the
 *     client only (EXPIRY_NOTICE_EMAIL setting), never to employees,
 *     so the client can contact the company herself.
 *   - The Smart Wellness Admin can renew a company's Smart IDs for another 12 months.
 */
public class SmartIdExpiryService {

    public static final int NOTICE_DAYS = 30;

    private final Database db;

    public SmartIdExpiryService(Database db) {
        this.db = db;
    }

    // For the Admin Dashboard: one row per company with its Smart ID expiry dates
    public JSONArray expiryByCompany() throws SQLException {
        String sql = "SELECT companies.id, companies.company_name, " +
                     " COUNT(smart_ids.id) AS smart_ids, " +
                     " MIN(smart_ids.expires_at) AS next_expiry, " +
                     " SUM(CASE WHEN smart_ids.expires_at <= NOW() THEN 1 ELSE 0 END) AS expired, " +
                     " SUM(CASE WHEN smart_ids.expires_at > NOW() " +
                     "      AND smart_ids.expires_at <= NOW() + INTERVAL " + NOTICE_DAYS + " DAY THEN 1 ELSE 0 END) AS expiring_soon " +
                     "FROM companies JOIN smart_ids ON smart_ids.company_id = companies.id " +
                     "GROUP BY companies.id, companies.company_name " +
                     "ORDER BY next_expiry";

        JSONArray list = new JSONArray();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                JSONObject company = new JSONObject();
                company.put("company_id", rs.getInt("id"));
                company.put("company_name", rs.getString("company_name"));
                company.put("smart_ids", rs.getInt("smart_ids"));
                company.put("next_expiry", dateText(rs.getTimestamp("next_expiry")));
                company.put("expired", rs.getInt("expired"));
                company.put("expiring_soon", rs.getInt("expiring_soon"));
                list.put(company);
            }
        }
        return list;
    }

    // Renew all of a company's Smart IDs: they now expire 12 months from today.
    // Gives back how many Smart IDs were renewed.
    public int renewCompany(int companyId) throws SQLException {
        String sql = "UPDATE smart_ids SET expires_at = NOW() + INTERVAL 12 MONTH, expiry_notice_sent = 0 " +
                     "WHERE company_id = ?";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setInt(1, companyId);
            return ps.executeUpdate();
        }
    }

    // Runs once a day (see Main.java). Finds companies whose Smart IDs expire
    // in the next 30 days and emails the client ONCE about each company.
    // Gives back how many emails were sent.
    public int sendExpiryNotices() throws SQLException {
        String to = System.getenv("EXPIRY_NOTICE_EMAIL"); // the client's email address

        // Step 1: companies with Smart IDs expiring soon that we haven't emailed about yet
        String sql = "SELECT companies.id, companies.company_name, " +
                     " COUNT(*) AS how_many, MIN(smart_ids.expires_at) AS first_expiry " +
                     "FROM smart_ids JOIN companies ON companies.id = smart_ids.company_id " +
                     "WHERE smart_ids.expiry_notice_sent = 0 " +
                     " AND smart_ids.expires_at <= NOW() + INTERVAL " + NOTICE_DAYS + " DAY " +
                     "GROUP BY companies.id, companies.company_name";

        JSONArray companies = new JSONArray();
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                JSONObject company = new JSONObject();
                company.put("id", rs.getInt("id"));
                company.put("name", rs.getString("company_name"));
                company.put("how_many", rs.getInt("how_many"));
                company.put("first_expiry", dateText(rs.getTimestamp("first_expiry")));
                companies.put(company);
            }
        }

        // Step 2: one email per company, to the client only
        int sent = 0;
        for (int i = 0; i < companies.length(); i++) {
            JSONObject company = companies.getJSONObject(i);

            String subject = "Smart IDs expiring soon: " + company.getString("name");
            String body = "Hello,\n\n"
                    + company.getInt("how_many") + " Smart ID(s) for " + company.getString("name")
                    + " expire within the next " + NOTICE_DAYS + " days (or have already expired).\n"
                    + "The first expiry date is " + company.getString("first_expiry") + ".\n\n"
                    + "Employees can't sign in with an expired Smart ID. You may want to contact the company "
                    + "about renewing. To renew, sign in as the Smart Wellness Admin and click "
                    + "\"Renew 12 months\" on the Admin Dashboard.\n\n"
                    + "This is an automatic message from Smart Wellness.";

            if (EmailSender.send(to, subject, body)) {
                markNoticeSent(company.getInt("id"));
                sent = sent + 1;
            }
        }
        return sent;
    }

    // Remember that the client was emailed about these Smart IDs, so it only happens once
    private void markNoticeSent(int companyId) throws SQLException {
        String sql = "UPDATE smart_ids SET expiry_notice_sent = 1 " +
                     "WHERE company_id = ? AND expiry_notice_sent = 0 " +
                     " AND expires_at <= NOW() + INTERVAL " + NOTICE_DAYS + " DAY";
        try (PreparedStatement ps = db.getConnection().prepareStatement(sql)) {
            ps.setInt(1, companyId);
            ps.executeUpdate();
        }
    }

    // "2027-12-07" style date, or "" if there is none
    private String dateText(Timestamp time) {
        if (time == null) {
            return "";
        }
        return time.toLocalDateTime().format(DateTimeFormatter.ISO_LOCAL_DATE);
    }
}
