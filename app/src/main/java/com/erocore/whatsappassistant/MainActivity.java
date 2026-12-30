package com.erocore.whatsappassistant;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.*;
import android.content.SharedPreferences;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private LinearLayout root;
    private TextView status, count;
    private EditText contacts, reply, delay, token;
    private Switch auto, useAi;
    private CheckBox aiConsent;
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
    private EditText field(String hint, String value, int lines, boolean secret) {
        EditText e = new EditText(this); e.setTextColor(white); e.setHintTextColor(muted); e.setHint(hint);
        e.setText(value); e.setTextSize(14); e.setPadding(10,8,10,8); e.setMinLines(lines);
        if (secret) e.setInputType(129);
        e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(green)); return e;
    }
    private Button button(String label, Runnable run) {
        Button b = new Button(this); b.setText(label); b.setTextColor(white); b.setAllCaps(false);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(green)); b.setOnClickListener(v -> run.run()); return b;
    }
    private void build() {
        root.addView(text("ER OCORE",12,true,green));
        root.addView(text("WhatsApp Assistant",27,true,white));
        root.addView(text("Private notification-based assistant",13,false,muted));
        status = text("",14,true,green); count = text("",13,false,muted);
        LinearLayout statusBox = new LinearLayout(this); statusBox.setOrientation(1); statusBox.addView(status); statusBox.addView(count); card(statusBox);

        section("Connection");
        card(button("Open notification access settings", () -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))));
        card(text("Enable Erocore WhatsApp Assistant in Android Notification Access. Message previews are read only to prepare a reply for a contact you allow.",13,false,muted));

        section("Automatic replies");
        auto = new Switch(this); auto.setText("Enable automatic replies"); auto.setTextColor(white);
        auto.setChecked(prefs.getBoolean("auto",false));
        auto.setOnCheckedChangeListener((v,checked)->prefs.edit().putBoolean("auto",checked).apply()); card(auto);
        contacts = field("Exact WhatsApp contact names, separated by commas",prefs.getString("contacts",""),3,false); card(contacts);
        root.addView(text("Only one-to-one notifications whose displayed sender exactly matches this list are eligible. Leave blank to reply to nobody. Group chats are skipped.",12,false,muted));
        reply = field("Fallback reply (used when AI is off)",prefs.getString("reply","Thanks for your message. I’ll get back to you soon."),3,false); card(reply);
        delay = field("Reply delay in seconds (5–120)",prefs.getString("delay","5"),1,false); card(delay);

        section("Groq AI connection");
        useAi = new Switch(this); useAi.setText("Use AI-generated replies"); useAi.setTextColor(white);
        useAi.setChecked(prefs.getBoolean("use_ai",false)); card(useAi);
        token = field("APP_ACCESS_TOKEN from your Vercel environment",prefs.getString("app_token",""),1,true); card(token);
        aiConsent = new CheckBox(this); aiConsent.setText("I agree that eligible message text may be sent to the Erocore backend and Groq to generate a reply."); aiConsent.setTextColor(white);
        aiConsent.setTextSize(13); aiConsent.setChecked(prefs.getBoolean("ai_consent",false)); card(aiConsent);
        card(text("AI sends the selected incoming message text to your Vercel backend, then to Groq. Do not use this for sensitive conversations. The token is stored in this app's private settings; it is not perfectly secret on a rooted or compromised phone.",12,false,muted));
        card(button("Save settings", this::save));
        card(button("Pause assistant", () -> { prefs.edit().putBoolean("auto",false).apply(); auto.setChecked(false); }));

        section("Privacy & limitations");
        card(text("• No WhatsApp login, QR code, OTP or session access.\n• No View Once or disappearing-media saving.\n• Replies require WhatsApp to expose a supported notification reply action.\n• Android battery settings may pause background listening.\n• Test with a trusted contact before enabling automatic replies.",13,false,muted));
        refresh();
    }
    private void save() {
        String d = delay.getText().toString().trim();
        int seconds; try { seconds = Integer.parseInt(d); } catch(Exception e) { seconds=5; }
        seconds = Math.max(5,Math.min(120,seconds));
        boolean consent = aiConsent.isChecked();
        boolean ai = useAi.isChecked() && consent && !token.getText().toString().trim().isEmpty();
        prefs.edit().putString("contacts",contacts.getText().toString()).putString("reply",reply.getText().toString().trim())
            .putString("delay",String.valueOf(seconds)).putString("app_token",token.getText().toString().trim())
            .putBoolean("ai_consent",consent).putBoolean("use_ai",ai).apply();
        delay.setText(String.valueOf(seconds));
        if (useAi.isChecked() && !ai) {
            useAi.setChecked(false);
            Toast.makeText(this,"To enable AI, add your token and tick the consent box.",Toast.LENGTH_LONG).show();
        } else Toast.makeText(this,"Settings saved on this device",Toast.LENGTH_SHORT).show();
    }
    private void refresh() {
        String enabled = Settings.Secure.getString(getContentResolver(),"enabled_notification_listeners");
        boolean access = enabled != null && enabled.contains(getPackageName());
        status.setText(access ? "● Notification access enabled" : "○ Notification access not enabled");
        count.setText("WhatsApp notifications seen: " + prefs.getInt("seen",0));
    }
    @Override protected void onResume(){ super.onResume(); if(root!=null) refresh(); }
}
