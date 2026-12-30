package com.erocore.whatsappassistant;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.content.SharedPreferences;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private LinearLayout root;
    private TextView status, count;
    private EditText contacts, reply, delay;
    private Switch auto;
    private final int bg = Color.rgb(8,16,29), panel = Color.rgb(18,31,49), green = Color.rgb(16,185,129), white = Color.WHITE, muted = Color.rgb(158,177,196);

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences("assistant", MODE_PRIVATE);
        getWindow().setStatusBarColor(bg); getWindow().setNavigationBarColor(bg);
        root = new LinearLayout(this); root.setOrientation(1); root.setPadding(22,22,22,30); root.setBackgroundColor(bg);
        ScrollView scroll = new ScrollView(this); scroll.addView(root); setContentView(scroll);
        build();
    }
    private TextView text(String s, int size, boolean bold, int color) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); t.setPadding(0,5,0,8); return t;
    }
    private void section(String title) { root.addView(text(title,17,true,white)); }
    private void card(View v) {
        LinearLayout box = new LinearLayout(this); box.setOrientation(1); box.setPadding(16,14,16,14);
        box.setBackgroundColor(panel); LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,7,0,12);
        box.addView(v); root.addView(box,lp);
    }
    private EditText field(String hint, String value, int lines) {
        EditText e = new EditText(this); e.setTextColor(white); e.setHintTextColor(muted); e.setHint(hint);
        e.setText(value); e.setTextSize(14); e.setPadding(10,8,10,8); e.setMinLines(lines);
        e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(green)); return e;
    }
    private Button button(String label, Runnable run) {
        Button b = new Button(this); b.setText(label); b.setTextColor(white); b.setAllCaps(false);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(green)); b.setOnClickListener(v -> run.run()); return b;
    }
    private void build() {
        root.addView(text("ER OCORE",12,true,green));
        root.addView(text("WhatsApp Assistant",27,true,white));
        root.addView(text("Private, on-device notification assistant",13,false,muted));
        status = text("",14,true,green); count = text("",13,false,muted);
        LinearLayout statusBox = new LinearLayout(this); statusBox.setOrientation(1); statusBox.addView(status); statusBox.addView(count); card(statusBox);

        section("Connection");
        card(button("Open notification access settings", () -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))));
        card(text("Enable Erocore WhatsApp Assistant in Android Notification Access. Android may show message previews here; keep your phone locked and protected.",13,false,muted));
        section("Automatic replies");
        auto = new Switch(this); auto.setText("Enable automatic replies"); auto.setTextColor(white);
        auto.setChecked(prefs.getBoolean("auto",false));
        auto.setOnCheckedChangeListener((v,checked)->prefs.edit().putBoolean("auto",checked).apply()); card(auto);
        contacts = field("Exact WhatsApp contact names, separated by commas",prefs.getString("contacts",""),3); card(contacts);
        root.addView(text("Only notifications whose displayed sender name exactly matches this list are eligible. Leave blank to reply to nobody.",12,false,muted));
        reply = field("Your automatic reply",prefs.getString("reply","Thanks for your message. I’ll get back to you soon."),3); card(reply);
        delay = field("Reply delay in seconds (5–120)",prefs.getString("delay","5"),1); card(delay);
        card(button("Save settings", this::save));
        section("AI reply engine");
        card(text("AI replies are not active in this build. The app currently uses the reply text you set above. Gemini/Firebase needs a Firebase project configuration before it can be safely enabled; no API key is embedded in this APK.",13,false,muted));
        section("Privacy & limitations");
        card(text("• No WhatsApp login, QR code, OTP or session access.\n• No View Once or disappearing-media saving.\n• Replies work only when WhatsApp exposes a supported notification reply action.\n• Android battery settings may pause background listening.\n• Message content is processed locally by this app; it is not uploaded to Erocore.",13,false,muted));
        card(button("Pause assistant", () -> { prefs.edit().putBoolean("auto",false).apply(); auto.setChecked(false); }));
        refresh();
    }
    private void save() {
        String d = delay.getText().toString().trim();
        int seconds; try { seconds = Integer.parseInt(d); } catch(Exception e) { seconds=5; }
        seconds = Math.max(5,Math.min(120,seconds));
        prefs.edit().putString("contacts",contacts.getText().toString()).putString("reply",reply.getText().toString().trim())
            .putString("delay",String.valueOf(seconds)).apply();
        delay.setText(String.valueOf(seconds));
        Toast.makeText(this,"Settings saved on this device",Toast.LENGTH_SHORT).show();
    }
    private void refresh() {
        boolean enabled = Settings.Secure.getString(getContentResolver(),"enabled_notification_listeners") != null &&
            Settings.Secure.getString(getContentResolver(),"enabled_notification_listeners").contains(getPackageName());
        status.setText(enabled ? "● Notification access enabled" : "○ Notification access not enabled");
        count.setText("WhatsApp notifications seen: " + prefs.getInt("seen",0));
    }
    @Override protected void onResume(){ super.onResume(); if(root!=null) refresh(); }
}
