package com.erocore.whatsappassistant;

import android.app.Notification;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.app.RemoteInput;
import java.util.Locale;

public class WhatsAppNotificationListener extends NotificationListenerService {
    private final Handler handler = new Handler(Looper.getMainLooper());
    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null || !"com.whatsapp".equals(sbn.getPackageName())) return;
        SharedPreferences p = getSharedPreferences("assistant", Context.MODE_PRIVATE);
        p.edit().putInt("seen",p.getInt("seen",0)+1).apply();
        if (!p.getBoolean("auto",false)) return;
        Notification n = sbn.getNotification();
        if (n == null || n.extras == null) return;
        CharSequence titleCs = n.extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence textCs = n.extras.getCharSequence(Notification.EXTRA_TEXT);
        if (titleCs == null || textCs == null || textCs.length() == 0) return;
        String sender = titleCs.toString().trim();
        String body = textCs.toString().trim();
        if (sender.isEmpty() || body.isEmpty() || sender.equalsIgnoreCase("WhatsApp")) return;
        CharSequence conversationTitle = n.extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE);
        if (conversationTitle != null && conversationTitle.length() > 0) return;
        String key = sbn.getKey();
        String eventId = key + ":" + sbn.getPostTime();
        String eventPref = "last_event_" + Integer.toHexString(key.hashCode());
        if (eventId.equals(p.getString(eventPref, ""))) return;
        p.edit().putString(eventPref, eventId).apply();
        String list = p.getString("contacts","");
        boolean allowed = false;
        for (String item : list.split(",")) if (!item.trim().isEmpty() && item.trim().equalsIgnoreCase(sender)) allowed = true;
        if (!allowed) return;
        if (body.toLowerCase(Locale.ROOT).contains("new message") || body.toLowerCase(Locale.ROOT).contains("messages")) return;
        RemoteInput[] inputs = null; PendingIntent actionIntent = null;
        for (Notification.Action action : n.actions == null ? new Notification.Action[0] : n.actions) {
            if (action.getRemoteInputs() != null && action.getRemoteInputs().length > 0) {
                inputs = action.getRemoteInputs(); actionIntent = action.actionIntent; break;
            }
        }
        if (inputs == null || actionIntent == null) return;
        final RemoteInput[] finalInputs = inputs; final PendingIntent finalIntent = actionIntent;
        final SharedPreferences prefs = p;
        boolean useAi = p.getBoolean("use_ai",false) && p.getBoolean("ai_consent",false) && !p.getString("app_token","").isEmpty();
        if (useAi) {
            GroqReplyClient.generateReply(this, body, new GroqReplyClient.Callback() {
                @Override public void onSuccess(String generated) {
                    scheduleReply(prefs, finalIntent, finalInputs, generated);
                }
                @Override public void onError(String reason) {
                    // If AI fails, do not silently send a different message.
                }
            });
        } else {
            String message = p.getString("reply","Thanks for your message. I’ll get back to you soon.");
            if (!message.trim().isEmpty()) scheduleReply(p, finalIntent, finalInputs, message);
        }
    }
    private void scheduleReply(SharedPreferences p, PendingIntent intent, RemoteInput[] inputs, String message) {
        int seconds; try { seconds = Integer.parseInt(p.getString("delay","5")); } catch(Exception e) { seconds=5; }
        seconds = Math.max(5,Math.min(120,seconds));
        handler.postDelayed(() -> sendReply(intent,inputs,message),seconds * 1000L);
    }
    private void sendReply(PendingIntent intent, RemoteInput[] inputs, String message) {
        if (!getSharedPreferences("assistant", Context.MODE_PRIVATE).getBoolean("auto", false)) return;
        try {
            Bundle results = new Bundle();
            for (RemoteInput input : inputs) results.putCharSequence(input.getResultKey(),message);
            Intent fillIn = new Intent();
            RemoteInput.addResultsToIntent(inputs,fillIn,results);
            intent.send(this,0,fillIn);
        } catch (Exception ignored) { }
    }
}
