package com.smartwellness.api.servlets;

import com.smartwellness.api.util.JsonUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class ChatServlet extends ApiServlet {
    private static final String OPENAI_CHAT = "https://api.openai.com/v1/chat/completions";
    private static final int MAX_MESSAGE_LENGTH = 1500;
    private static final int MAX_HISTORY_MESSAGES = 6;

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (login(req, resp, "employee", "leader", "company_admin") == null) return;


        String url = setting("AI_CHAT_URL", null);
        String apiKey = setting("AI_API_KEY", "OPENAI_API_KEY");
        String model = setting("AI_CHAT_MODEL", "OPENAI_CHAT_MODEL");

        if (url == null) {
            url = OPENAI_CHAT;
            if (apiKey == null) {
                JsonUtil.error(resp, 503, "The wellness assistant is unavailable right now.");
                return;
            }
        }
        if (model == null) {
            JsonUtil.error(resp, 503, "The wellness assistant is unavailable right now.");
            return;
        }

        JSONArray messages;
        try {
            messages = conversation(JsonUtil.readBody(req));
        } catch (IllegalArgumentException e) {
            fail(resp, e);
            return;
        }

        // What we send to the AI: the model name, the conversation, and a length limit
        JSONObject question = new JSONObject();
        question.put("model", model);
        question.put("messages", messages);
        // The length limit has a different name depending on the service
        if (url.equals(OPENAI_CHAT)) {
            question.put("max_completion_tokens", 500); 
        } else {
            question.put("max_tokens", 500);          
        }

        HttpRequest.Builder builder;
        try {
            builder = HttpRequest.newBuilder(URI.create(url));
        } catch (IllegalArgumentException e) {
            log("AI_CHAT_URL is not a valid web address");
            JsonUtil.error(resp, 503, "The wellness assistant is unavailable right now.");
            return;
        }
        builder.timeout(Duration.ofSeconds(60)); 
        builder.header("Content-Type", "application/json");
        if (apiKey != null) {
            builder.header("Authorization", "Bearer " + apiKey); 
        }
        HttpRequest request = builder.POST(HttpRequest.BodyPublishers.ofString(question.toString())).build();

        String reply;
        try {
            HttpResponse<String> result = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (result.statusCode() / 100 != 2) {
                log("Wellness chat provider returned HTTP " + result.statusCode());
                JsonUtil.error(resp, 502, "The wellness assistant could not reply. Please try again later.");
                return;
            }
            reply = new JSONObject(result.body()).getJSONArray("choices").getJSONObject(0)
                    .getJSONObject("message").optString("content", "").trim();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            JsonUtil.error(resp, 503, "The wellness assistant is unavailable right now.");
            return;
        } catch (IOException | JSONException e) {
            JsonUtil.error(resp, 502, "The wellness assistant could not reply. Please try again later.");
            return;
        }

        if (reply.isBlank()) {
            JsonUtil.error(resp, 502, "The wellness assistant returned an empty reply. Please try again.");
            return;
        }
        JsonUtil.send(resp, 200, new JSONObject().put("reply", plainText(reply)));
    }

    // Turns the AI's answer into plain text, in case it still uses Markdown:
    // removes **bold**, # headings and table lines, and turns table rows into simple lines.
    private static String plainText(String reply) {
        StringBuilder clean = new StringBuilder();
        for (String line : reply.split("\n")) {
            String text = line.trim();

            // skip table divider lines like |-----|-----|
            if (text.matches("^\\|?[\\s:|-]*-{3,}[\\s:|-]*$")) {
                continue;
            }
            // a table row "| a | b | c |" becomes "a - b - c"
            if (text.startsWith("|") && text.endsWith("|") && text.length() > 1) {
                text = text.substring(1, text.length() - 1).trim().replaceAll("\\s*\\|\\s*", " - ");
            }
            text = text.replaceAll("^#+\\s*", "");          // # headings
            text = text.replace("**", "").replace("__", "");  // bold
            text = text.replaceAll("^[*-]\\s+", "• ");        // bullet points

            clean.append(text).append("\n");
        }
        return clean.toString().trim();
    }

    // Reads a setting. If it's empty, tries the old name (if there is one).
    // Gives back null when neither is set.
    private static String setting(String name, String oldName) {
        String value = System.getenv(name);
        if ((value == null || value.isBlank()) && oldName != null) {
            value = System.getenv(oldName);
        }
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private JSONArray conversation(JSONObject body) {
        String question = body.optString("message", "").trim();
        if (question.isEmpty() || question.length() > MAX_MESSAGE_LENGTH) {
            throw new IllegalArgumentException("Enter a message of up to 1500 characters.");
        }

        JSONArray messages = new JSONArray().put(new JSONObject().put("role", "system")
                .put("content", "Provide concise, general information about menopause, midlife health, and "
                        + "workplace wellness. Do not diagnose or give personalized medical advice. "
                        + "For personal medical concerns, encourage the user to speak with a healthcare professional. "
                        + "Write in plain text only: no Markdown, no asterisks, no tables and no headings. "
                        + "Use short paragraphs, or simple numbered lines for a list. Keep answers under 150 words."));
        JSONArray history = body.optJSONArray("history");
        if (history != null) {
            for (int i = Math.max(0, history.length() - MAX_HISTORY_MESSAGES); i < history.length(); i++) {
                JSONObject entry = history.optJSONObject(i);
                if (entry == null) continue;
                String role = entry.optString("role", "");
                String content = entry.optString("content", "").trim();
                if (("user".equals(role) || "assistant".equals(role)) && !content.isEmpty()) {
                    messages.put(new JSONObject().put("role", role)
                            .put("content", content.substring(0, Math.min(content.length(), MAX_MESSAGE_LENGTH))));
                }
            }
        }
        return messages.put(new JSONObject().put("role", "user").put("content", question));
    }
}
