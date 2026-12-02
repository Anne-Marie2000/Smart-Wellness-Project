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
    private static final URI OPENAI_CHAT = URI.create("https://api.openai.com/v1/chat/completions");
    private static final int MAX_MESSAGE_LENGTH = 1500;
    private static final int MAX_HISTORY_MESSAGES = 6;

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (login(req, resp, "employee", "leader", "company_admin") == null) return;

        String apiKey = System.getenv("OPENAI_API_KEY");
        String model = System.getenv("OPENAI_CHAT_MODEL");
        if (apiKey == null || apiKey.isBlank() || model == null || model.isBlank()) {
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

        HttpRequest request = HttpRequest.newBuilder(OPENAI_CHAT)
                .timeout(Duration.ofSeconds(25))
                .header("Authorization", "Bearer " + apiKey.trim())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(new JSONObject()
                        .put("model", model.trim())
                        .put("messages", messages)
                        .put("max_completion_tokens", 500)
                        .toString()))
                .build();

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
        JsonUtil.send(resp, 200, new JSONObject().put("reply", reply));
    }

    private JSONArray conversation(JSONObject body) {
        String question = body.optString("message", "").trim();
        if (question.isEmpty() || question.length() > MAX_MESSAGE_LENGTH) {
            throw new IllegalArgumentException("Enter a message of up to 1500 characters.");
        }

        JSONArray messages = new JSONArray().put(new JSONObject().put("role", "system")
                .put("content", "Provide concise, general information about menopause, midlife health, and "
                        + "workplace wellness. Do not diagnose or give personalized medical advice. "
                        + "For personal medical concerns, encourage the user to speak with a healthcare professional."));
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
