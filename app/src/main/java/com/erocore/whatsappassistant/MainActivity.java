package com.erocore.whatsappassistant;

import android.app.Activity;
import android.app.ProgressDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private LinearLayout root, content, nav;
    private int page = 0;
    private final int bg=Color.rgb(8,15,27), panel=Color.rgb(19,31,48), green=Color.rgb(16,185,129), white=Color.WHITE, muted=Color.rgb(154,174,194);
    private EditText contacts, reply, delay, pairingCode;
    private Switch auto, useAi;
    private CheckBox consent;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs=getSharedPreferences("assistant",MODE_PRIVATE);
        getWindow().setStatusBarColor(bg); getWindow().setNavigationBarColor(bg);
        root=new LinearLayout(this); root.setOrientation(1); root.setBackgroundColor(bg);
        setContentView(root);
        LinearLayout header=new LinearLayout(this); header.setOrientation(1); header.setPadding(dp(20),dp(18),dp(20),dp(12));
        TextView brand=txt("ER OCORE  /  PERSONAL TOOLS",11,true,green);
        header.addView(brand); root.addView(header);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true);
        content=new LinearLayout(this); content.setOrientation(1); content.setPadding(dp(18),dp(8),dp(18),dp(24));
        scroll.addView(content); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        nav=new LinearLayout(this); nav.setPadding(dp(8),dp(8),dp(8),dp(8)); nav.setBackgroundColor(panel);
        root.addView(nav); render();
    }
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    private TextView txt(String s,int size,boolean bold,int color){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);t.setPadding(0,dp(4),0,dp(7));return t;
    }
    private void title(String s,String sub){content.addView(txt(s,25,true,white));content.addView(txt(sub,13,false,muted));}
    private void card(View v){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(16),dp(14),dp(16),dp(14));box.setBackgroundColor(panel);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.setMargins(0,dp(7),0,dp(7));box.addView(v);content.addView(box,p);
    }
    private void heading(String s){TextView t=txt(s,15,true,white);t.setPadding(0,dp(15),0,dp(4));content.addView(t);}
    private EditText field(String hint,String value,int lines){
        EditText e=new EditText(this);e.setText(value);e.setHint(hint);e.setTextColor(white);e.setHintTextColor(muted);e.setTextSize(14);e.setMinLines(lines);
        e.setPadding(dp(10),dp(8),dp(10),dp(8));e.setBackgroundTintList(android.content.res.ColorStateList.valueOf(green));return e;
    }
    private Button btn(String label,Runnable action){
        Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(white);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(green));
        b.setOnClickListener(v->action.run());return b;
    }
    private Switch toggle(String label,boolean checked,java.util.function.Consumer<Boolean> save){
        Switch s=new Switch(this);s.setText(label);s.setTextColor(white);s.setTextSize(15);s.setChecked(checked);
        s.setOnCheckedChangeListener((v,c)->save.accept(c));return s;
    }
    private void render(){
        content.removeAllViews();nav.removeAllViews();
        String[] labels={"Home","Replies","AI","Settings"};
        for(int i=0;i<labels.length;i++){
            final int target=i;TextView item=txt(labels[i],13,true,page==i?green:muted);item.setGravity(Gravity.CENTER);
            item.setPadding(dp(8),dp(8),dp(8),dp(8));nav.addView(item,new LinearLayout.LayoutParams(0,-2,1));
            item.setOnClickListener(v->{saveVisible();page=target;render();});
        }
        if(page==0) dashboard(); else if(page==1) replies(); else if(page==2) aiPage(); else settings();
    }
    private void dashboard(){
        title("Your assistant","A simple overview of your WhatsApp automation.");
        boolean enabled=notificationAccess();
        LinearLayout status=new LinearLayout(this);status.setOrientation(1);
        status.addView(txt(enabled?"● Notification access connected":"○ Notification access needs setup",15,true,enabled?green:Color.rgb(251,191,36)));
        status.addView(txt("WhatsApp notifications seen: "+prefs.getInt("seen",0),13,false,muted));
        card(status);
        heading("Quick controls");
        auto=toggle("Automatic replies",prefs.getBoolean("auto",false),v->prefs.edit().putBoolean("auto",v).apply());card(auto);
        card(btn("Set up notification access",()->startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))));
        card(btn("Manage allowed contacts",()->{saveVisible();page=1;render();}));
        card(btn("Configure AI replies",()->{saveVisible();page=2;render();}));
        heading("Before you enable replies");
        card(txt("Add exact contact names on the Replies page. Start with automatic replies turned off and test with someone you trust. AI message text is sent to your configured backend when AI is enabled.",13,false,muted));
    }
    private void replies(){
        title("Reply rules","Choose who can receive automatic replies.");
        heading("Allowed contacts");
        contacts=field("Exact WhatsApp names, separated by commas",prefs.getString("contacts",""),3);card(contacts);
        card(txt("Only one-to-one chats matching these names are eligible. Group chats are skipped. Leave blank to reply to nobody.",12,false,muted));
        heading("Fallback message");
        reply=field("Your standard reply",prefs.getString("reply","Thanks for your message. I’ll get back to you soon."),3);card(reply);
        heading("Reply delay");
        delay=field("Seconds (5–120)",prefs.getString("delay","5"),1);card(delay);
        card(btn("Save reply rules",()->{saveVisible();Toast.makeText(this,"Reply rules saved",Toast.LENGTH_SHORT).show();}));
    }
    private void aiPage(){
        title("AI replies","Connect your AI service and test replies safely.");
        useAi=toggle("Use AI-generated replies",prefs.getBoolean("use_ai",false),v->prefs.edit().putBoolean("use_ai",v).apply());card(useAi);
        heading("Secure device connection");
        card(txt(SecureSessionStore.hasSession(this)?"This device has an active secure session.":"Connect this device once to enable AI replies.",13,false,muted));
        pairingCode=field("One-time setup code", "",1);pairingCode.setInputType(129);card(pairingCode);
        card(btn("Connect device",this::pairDevice));
        consent=new CheckBox(this);consent.setText("I agree that eligible message text may be sent to the Erocore backend and Groq to generate replies.");consent.setTextColor(white);consent.setTextSize(13);consent.setChecked(prefs.getBoolean("ai_consent",false));card(consent);
        card(txt("Your setup code is used once and is not stored. The app keeps a time-limited encrypted session. Avoid using AI on sensitive conversations.",12,false,muted));
        card(btn("Test AI (does not send a WhatsApp message)",this::testAi));
        card(btn("Save AI settings",()->{saveVisible();Toast.makeText(this,"AI settings saved",Toast.LENGTH_SHORT).show();}));
    }
    private void settings(){
        title("App settings","Permissions, privacy and app controls.");
        card(btn("Open Android notification access",()->startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))));
        card(btn("Pause all automatic replies",()->{prefs.edit().putBoolean("auto",false).apply();Toast.makeText(this,"Automatic replies paused",Toast.LENGTH_SHORT).show();}));
        heading("Privacy & limitations");
        card(txt("• The app does not log in to WhatsApp or request your WhatsApp QR code or OTP.\n• It cannot save View Once or disappearing media.\n• Replies depend on WhatsApp notification actions being available.\n• Android battery controls may affect background listening.\n• AI uses message text only after you enable consent.",13,false,muted));
        heading("About");
        card(txt("Erocore WhatsApp Assistant 0.7.0",13,true,white));
    }
    private boolean notificationAccess(){
        String e=Settings.Secure.getString(getContentResolver(),"enabled_notification_listeners");return e!=null&&e.contains(getPackageName());
    }
    private void saveVisible(){
        SharedPreferences.Editor e=prefs.edit();
        if(contacts!=null)e.putString("contacts",contacts.getText().toString());
        if(reply!=null)e.putString("reply",reply.getText().toString().trim());
        if(delay!=null){int d=5;try{d=Integer.parseInt(delay.getText().toString().trim());}catch(Exception ignored){}e.putString("delay",String.valueOf(Math.max(5,Math.min(120,d))));}
        if(consent!=null)e.putBoolean("ai_consent",consent.isChecked());
        if(useAi!=null)e.putBoolean("use_ai",useAi.isChecked()&&consent!=null&&consent.isChecked()&&SecureSessionStore.hasSession(this));
        if(auto!=null)e.putBoolean("auto",auto.isChecked());
        e.apply();
    }
    private void pairDevice(){
        String code=pairingCode.getText().toString().trim();if(code.isEmpty()){Toast.makeText(this,"Enter your one-time setup code.",Toast.LENGTH_LONG).show();return;}
        ProgressDialog p=new ProgressDialog(this);p.setMessage("Connecting device...");p.setCancelable(false);p.show();
        GroqReplyClient.pairDevice(this,code,new GroqReplyClient.Callback(){
            public void onSuccess(String r){if(isFinishing())return;p.dismiss();pairingCode.setText("");Toast.makeText(MainActivity.this,"Device connected securely",Toast.LENGTH_LONG).show();render();}
            public void onError(String r){if(isFinishing())return;p.dismiss();new android.app.AlertDialog.Builder(MainActivity.this).setTitle("Connection failed").setMessage("Check the backend setup and try again. "+r).setPositiveButton("OK",null).show();}
        });
    }
    private void testAi(){
        if(!SecureSessionStore.hasSession(this)){Toast.makeText(this,"Connect this device first.",Toast.LENGTH_LONG).show();return;}
        if(consent==null||!consent.isChecked()){Toast.makeText(this,"Please accept AI data-sharing consent first.",Toast.LENGTH_LONG).show();return;}
        prefs.edit().putBoolean("ai_consent",true).apply();
        ProgressDialog p=new ProgressDialog(this);p.setMessage("Testing AI...");p.setCancelable(false);p.show();
        GroqReplyClient.generateReply(this,"Hello, could you please tell me your business opening hours?",new GroqReplyClient.Callback(){
            public void onSuccess(String s){if(isFinishing())return;p.dismiss();new android.app.AlertDialog.Builder(MainActivity.this).setTitle("AI test successful").setMessage(s+"\n\nTest only — nothing was sent to WhatsApp.").setPositiveButton("OK",null).show();}
            public void onError(String s){if(isFinishing())return;p.dismiss();new android.app.AlertDialog.Builder(MainActivity.this).setTitle("AI test failed").setMessage(s).setPositiveButton("OK",null).show();}
        });
    }
    @Override protected void onResume(){super.onResume();if(content!=null&&page==0)render();}
    @Override protected void onPause(){saveVisible();super.onPause();}
}
