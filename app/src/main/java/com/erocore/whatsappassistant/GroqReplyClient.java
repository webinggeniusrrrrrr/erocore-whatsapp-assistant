package com.erocore.whatsappassistant;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class GroqReplyClient {
    public interface Callback { void onSuccess(String reply); void onError(String reason); }
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final String ENDPOINT = "https://erocore-whatsapp-assistant-api.vercel.app/api/chat";
    private GroqReplyClient() {}

    public static void generateReply(Context context, String incomingText, Callback callback) {
        SharedPreferences prefs = context.getSharedPreferences("assistant", Context.MODE_PRIVATE);
        String token = prefs.getString("app_token", "").trim();
        EXECUTOR.execute(() -> {
            HttpURLConnection connection = null;
            try {
                if (token.isEmpty()) throw new IllegalStateException("Missing app access token");
                connection = (HttpURLConnection) new URL(ENDPOINT).openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(25000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                connection.setRequestProperty("Authorization", "Bearer " + token);
                JSONObject message = new JSONObject();
                message.put("role", "user");
                message.put("content", incomingText.length() > 3000 ? incomingText.substring(0,3000) : incomingText);
                JSONArray messages = new JSONArray(); messages.put(message);
                JSONObject payload = new JSONObject(); payload.put("messages", messages);
                byte[] bytes = payload.toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream out = connection.getOutputStream()) { out.write(bytes); }
                int code = connection.getResponseCode();
                InputStream stream = code >= 200 && code < 300 ? connection.getInputStream() : connection.getErrorStream();
                StringBuilder response = new StringBuilder();
                if (stream != null) {
                    try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                        String line; while ((line = reader.readLine()) != null) response.append(line);
                    }
                }
                if (code < 200 || code >= 300) throw new IllegalStateException("Backend returned HTTP " + code);
                JSONObject result = new JSONObject(response.toString());
                String reply = result.optString("reply", "").trim();
                if (reply.isEmpty()) throw new IllegalStateException("AI returned an empty reply");
                MAIN.post(() -> callback.onSuccess(reply));
            } catch (Exception e) {
                MAIN.post(() -> callback.onError(e.getMessage() == null ? "AI request failed" : e.getMessage()));
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }
}
