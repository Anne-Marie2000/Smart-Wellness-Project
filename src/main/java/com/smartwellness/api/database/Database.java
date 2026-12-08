package com.smartwellness.api.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/*
 * Opens one connection to our MySQL database and makes sure all the
 * tables we need exist. If a table is already there, CREATE TABLE IF
 * NOT EXISTS just skips it, so it's safe to run this every time the
 * app starts.
 */
public class Database {
    private Connection connection;

    // host e.g. "localhost", port e.g. 3306
    // dbName must already exist (CREATE DATABASE wellness;)
    public Database(String host, int port, String dbName, String user, String password) throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC driver not found on classpath.", e);
        }

        String url = "jdbc:mysql://" + host + ":" + port + "/" + dbName
            + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";

        connection = DriverManager.getConnection(url, user, password);

        createTablesIfNeeded();
        createSprint2Tables();
        createSprint3Tables();
        setUpSmartIdExpiry();
    }

    public Connection getConnection() {
        return connection;
    }

    // ---------------------------------------------------------------
    // Sprint 1 tables (unchanged)
    // ---------------------------------------------------------------
    private void createTablesIfNeeded() throws SQLException {
        Statement statement = connection.createStatement();

        statement.execute(
            "CREATE TABLE IF NOT EXISTS companies (" +
            " id INT PRIMARY KEY AUTO_INCREMENT," +
            " company_name VARCHAR(255) NOT NULL," +
            " industry VARCHAR(255) NOT NULL," +
            " company_size VARCHAR(255) NOT NULL," +
            " employee_count INT NOT NULL," +
            " contact_name VARCHAR(255) NOT NULL," +
            " job_title VARCHAR(255) NOT NULL," +
            " work_email VARCHAR(255) NOT NULL," +
            " phone_number VARCHAR(255) NOT NULL," +
            " alternate_email VARCHAR(255)," +
            " two_factor_enabled TINYINT(1) NOT NULL DEFAULT 0," +
            " created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP" +
            ")"
        );

        statement.execute(
            "CREATE TABLE IF NOT EXISTS smart_ids (" +
            " id INT PRIMARY KEY AUTO_INCREMENT," +
            " code VARCHAR(32) UNIQUE NOT NULL," +
            " company_id INT NOT NULL," +
            " intended_role VARCHAR(50) NOT NULL," +
            " is_redeemed TINYINT(1) NOT NULL DEFAULT 0," +
            " redeemed_by_user_id INT," +
            " expires_at TIMESTAMP NULL DEFAULT (CURRENT_TIMESTAMP + INTERVAL 12 MONTH)," +
            " created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            " FOREIGN KEY (company_id) REFERENCES companies(id)" +
            ")"
        );

        statement.execute(
            "CREATE TABLE IF NOT EXISTS users (" +
            " id INT PRIMARY KEY AUTO_INCREMENT," +
            " email VARCHAR(255) UNIQUE NOT NULL," +
            " password_hash VARCHAR(255) NOT NULL," +
            " full_name VARCHAR(255) NOT NULL," +
            " role VARCHAR(50) NOT NULL," +
            " company_id INT," +
            " created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            " FOREIGN KEY (company_id) REFERENCES companies(id)" +
            ")"
        );

        statement.execute(
            "CREATE TABLE IF NOT EXISTS resources (" +
            " id INT PRIMARY KEY AUTO_INCREMENT," +
            " title VARCHAR(255) NOT NULL," +
            " category VARCHAR(100)," +
            " body TEXT NOT NULL," +
            " company_id INT," +
            " created_by INT NOT NULL," +
            " created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            " FOREIGN KEY (created_by) REFERENCES users(id)," +
            " FOREIGN KEY (company_id) REFERENCES companies(id)" +
            ")"
        );

        statement.execute(
            "CREATE TABLE IF NOT EXISTS wellness_events (" +
            " id INT PRIMARY KEY AUTO_INCREMENT," +
            " title VARCHAR(255) NOT NULL," +
            " description TEXT," +
            " company_id INT NOT NULL," +
            " event_date DATETIME NOT NULL," +
            " created_by INT NOT NULL," +
            " created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            " FOREIGN KEY (company_id) REFERENCES companies(id)," +
            " FOREIGN KEY (created_by) REFERENCES users(id)" +
            ")"
        );

        // engagement = event registrations (one row per user per event)
        statement.execute(
            "CREATE TABLE IF NOT EXISTS engagement (" +
            " id INT PRIMARY KEY AUTO_INCREMENT," +
            " user_id INT NOT NULL," +
            " event_id INT NOT NULL," +
            " joined_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            " UNIQUE (user_id, event_id)," +
            " FOREIGN KEY (user_id) REFERENCES users(id)," +
            " FOREIGN KEY (event_id) REFERENCES wellness_events(id)" +
            ")"
        );

        statement.execute(
            "CREATE TABLE IF NOT EXISTS surveys (" +
            " id INT PRIMARY KEY AUTO_INCREMENT," +
            " title VARCHAR(255) NOT NULL," +
            " company_id INT NOT NULL," +
            " created_by INT NOT NULL," +
            " is_anonymous TINYINT(1) NOT NULL DEFAULT 1," +
            " created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            " FOREIGN KEY (company_id) REFERENCES companies(id)," +
            " FOREIGN KEY (created_by) REFERENCES users(id)" +
            ")"
        );

        statement.execute(
            "CREATE TABLE IF NOT EXISTS survey_questions (" +
            " id INT PRIMARY KEY AUTO_INCREMENT," +
            " survey_id INT NOT NULL," +
            " question_text TEXT NOT NULL," +
            " question_type VARCHAR(50) NOT NULL," +
            " options TEXT," +
            " FOREIGN KEY (survey_id) REFERENCES surveys(id)" +
            ")"
        );

        statement.execute(
            "CREATE TABLE IF NOT EXISTS survey_responses (" +
            " id INT PRIMARY KEY AUTO_INCREMENT," +
            " survey_id INT NOT NULL," +
            " question_id INT NOT NULL," +
            " user_id INT NOT NULL," +
            " answer TEXT NOT NULL," +
            " submitted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            " UNIQUE (question_id, user_id)," +
            " FOREIGN KEY (survey_id) REFERENCES surveys(id)," +
            " FOREIGN KEY (question_id) REFERENCES survey_questions(id)," +
            " FOREIGN KEY (user_id) REFERENCES users(id)" +
            ")"
        );

        statement.close();
    }

    // ---------------------------------------------------------------
    // Sprint 2 additions: new tables + a few new columns on old tables
    // ---------------------------------------------------------------
    private void createSprint2Tables() throws SQLException {
        Statement statement = connection.createStatement();

        // benefits/accommodations an employee can look up (task 1)
        statement.execute(
            "CREATE TABLE IF NOT EXISTS benefits (" +
            " id INT PRIMARY KEY AUTO_INCREMENT," +
            " company_id INT NOT NULL," +
            " title VARCHAR(255) NOT NULL," +
            " category VARCHAR(100) NOT NULL," +
            " description TEXT NOT NULL," +
            " how_to_access TEXT," +
            " created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            " FOREIGN KEY (company_id) REFERENCES companies(id)" +
            ")"
        );

        // ROI snapshots (task 5). Only totals are stored here, never
        // anything about a single employee.
        statement.execute(
            "CREATE TABLE IF NOT EXISTS roi_metrics (" +
            " id INT PRIMARY KEY AUTO_INCREMENT," +
            " company_id INT NOT NULL," +
            " metric_type VARCHAR(30) NOT NULL," + // retention or productivity
            " employees INT NOT NULL," +
            " participants INT NOT NULL," +
            " participation_rate DECIMAL(5,1) NOT NULL," +
            " projected_units DECIMAL(12,2) NOT NULL," + // employees retained, or hours gained
            " projected_dollars DECIMAL(12,2) NOT NULL," +
            " calculated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            " FOREIGN KEY (company_id) REFERENCES companies(id)" +
            ")"
        );

        // who changed which employee account, and what they did (task 10)
        statement.execute(
            "CREATE TABLE IF NOT EXISTS employee_audit_log (" +
            " id INT PRIMARY KEY AUTO_INCREMENT," +
            " company_id INT NOT NULL," +
            " actor_user_id INT NOT NULL," +
            " target_user_id INT NOT NULL," +
            " action VARCHAR(30) NOT NULL," + // CREATE, UPDATE, DEACTIVATE
            " details TEXT," +
            " created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            " FOREIGN KEY (company_id) REFERENCES companies(id)," +
            " FOREIGN KEY (actor_user_id) REFERENCES users(id)," +
            " FOREIGN KEY (target_user_id) REFERENCES users(id)" +
            ")"
        );

        statement.close();

        // CREATE TABLE IF NOT EXISTS won't add columns to an old table,
        // so we check first and only ALTER if the column is missing.
        addColumnIfMissing("users", "is_active", "TINYINT(1) NOT NULL DEFAULT 1");
        addColumnIfMissing("wellness_events", "status", "VARCHAR(20) NOT NULL DEFAULT 'active'");
        addColumnIfMissing("resources", "audience", "VARCHAR(20) NOT NULL DEFAULT 'all'");
    }

    // ---------------------------------------------------------------
    // Sprint 3 additions
    // ---------------------------------------------------------------
    private void createSprint3Tables() throws SQLException {
        addColumnIfMissing("companies", "two_factor_enabled", "TINYINT(1) NOT NULL DEFAULT 0");
        Statement statement = connection.createStatement();

        statement.execute(
            "CREATE TABLE IF NOT EXISTS contact_messages (" +
            " id INT PRIMARY KEY AUTO_INCREMENT," +
            " name VARCHAR(120) NOT NULL," +
            " email VARCHAR(255) NOT NULL," +
            " subject VARCHAR(150) NOT NULL," +
            " message TEXT NOT NULL," +
            " created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP" +
            ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"
        );

        // One row every time someone uses the platform (for example, signs in).
        // Used by the Smart Wellness Admin's system analytics.
        statement.execute(
            "CREATE TABLE IF NOT EXISTS usage_log (" +
            " id INT PRIMARY KEY AUTO_INCREMENT," +
            " user_id INT NOT NULL," +
            " action VARCHAR(50) NOT NULL," + // for example: login
            " created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            " FOREIGN KEY (user_id) REFERENCES users(id)" +
            ")"
        );

        // Fully anonymous surveys: WHO finished a survey and WHAT they answered
        // are saved in two separate tables that can't be matched up.

        // Who has finished each survey (no answers here). Stops people answering twice.
        // No id and no time, and rows are kept in user order, not in the order
        // people submitted, so this table can't be lined up with survey_answers.
        statement.execute(
            "CREATE TABLE IF NOT EXISTS survey_completions (" +
            " survey_id INT NOT NULL," +
            " user_id INT NOT NULL," +
            " PRIMARY KEY (survey_id, user_id)," +
            " FOREIGN KEY (survey_id) REFERENCES surveys(id)," +
            " FOREIGN KEY (user_id) REFERENCES users(id)" +
            ")"
        );

        // What was answered (no name, no user id, no time)
        statement.execute(
            "CREATE TABLE IF NOT EXISTS survey_answers (" +
            " id INT PRIMARY KEY AUTO_INCREMENT," +
            " survey_id INT NOT NULL," +
            " question_id INT NOT NULL," +
            " answer TEXT NOT NULL," +
            " FOREIGN KEY (survey_id) REFERENCES surveys(id)," +
            " FOREIGN KEY (question_id) REFERENCES survey_questions(id)" +
            ")"
        );

        // Two-factor sign-in: one row for each 6-digit code we send.
        // challenge_id is a long random text the browser keeps while the person types the code.
        // The code itself is stored hashed, like a password.
        statement.execute(
            "CREATE TABLE IF NOT EXISTS two_factor_codes (" +
            " id INT PRIMARY KEY AUTO_INCREMENT," +
            " challenge_id VARCHAR(64) UNIQUE NOT NULL," +
            " user_id INT NOT NULL," +
            " code_hash VARCHAR(255) NOT NULL," +
            " expires_at TIMESTAMP NOT NULL," +
            " attempts INT NOT NULL DEFAULT 0," +  // wrong tries so far
            " is_used TINYINT(1) NOT NULL DEFAULT 0," +
            " created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP," +
            " FOREIGN KEY (user_id) REFERENCES users(id)" +
            ")"
        );

        statement.close();
    }

    // ---------------------------------------------------------------
    // Smart ID expiry (client request)
    // Every Smart ID expires 12 months after it is created.
    // ---------------------------------------------------------------
    private void setUpSmartIdExpiry() throws SQLException {
        // Remembers whether the client has already been emailed about this Smart ID
        addColumnIfMissing("resources", "media_url", "VARCHAR(2048) NULL");
        addColumnIfMissing("resources", "media_type", "VARCHAR(10) NULL");
        addColumnIfMissing("surveys", "opens_on", "DATE NULL");
        addColumnIfMissing("surveys", "closes_on", "DATE NULL");
        addColumnIfMissing("smart_ids", "expiry_notice_sent", "TINYINT(1) NOT NULL DEFAULT 0");

        Statement statement = connection.createStatement();

        // New Smart IDs get an expiry date 12 months from today automatically,
        // no matter which part of the app (or which SQL file) adds them.
        statement.execute(
            "ALTER TABLE smart_ids MODIFY expires_at TIMESTAMP NULL " +
            "DEFAULT (CURRENT_TIMESTAMP + INTERVAL 12 MONTH)"
        );

        // Older Smart IDs that have no expiry date yet: 12 months after they were created
        statement.execute(
            "UPDATE smart_ids SET expires_at = created_at + INTERVAL 12 MONTH WHERE expires_at IS NULL"
        );

        statement.close();
    }

    private void addColumnIfMissing(String table, String column, String definition) throws SQLException {
        String check = "SELECT COUNT(*) FROM information_schema.COLUMNS " +
                       "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?";
        try (PreparedStatement ps = connection.prepareStatement(check)) {
            ps.setString(1, table);
            ps.setString(2, column);
            ResultSet rs = ps.executeQuery();
            rs.next();
            if (rs.getInt(1) == 0) {
                try (Statement st = connection.createStatement()) {
                    st.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
                }
            }
        }
    }
}
