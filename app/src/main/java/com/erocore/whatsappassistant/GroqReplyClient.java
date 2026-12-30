package com.erocore.whatsappassistant;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
public final class GroqReplyClient {
 public interface Callback { void onSuccess(String reply); void onError(String reason); }
 private static final ExecutorService EXECUTOR=Executors.newSingleThreadExecutor();
 private static final Handler MAIN=new Handler(Looper.getMainLooper());
 private static final String BASE="https://erocore-whatsapp-assistant-api.vercel.app/api/";
 private GroqReplyClient(){}
 public static void pairDevice(Context context,String pairingCode,Callback callback){
  EXECUTOR.execute(()->{HttpURLConnection c=null;try{
   c=(HttpURLConnection)new URL(BASE+"pair").openConnection();c.setRequestMethod("POST");c.setConnectTimeout(15000);c.setReadTimeout(20000);c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");
   JSONObject b=new JSONObject();b.put("pairingCode",pairingCode);try(OutputStream o=c.getOutputStream()){o.write(b.toString().getBytes(StandardCharsets.UTF_8));}
   int code=c.getResponseCode();String response=read(c,code);if(code<200||code>=300)throw new IllegalStateException("Pairing service HTTP "+code);
   String token=new JSONObject(response).optString("token","");if(token.isEmpty())throw new IllegalStateException("No device session returned");
   SecureSessionStore.save(context,token);MAIN.post(()->callback.onSuccess("paired"));
  }catch(Exception e){MAIN.post(()->callback.onError(e.getMessage()==null?"Pairing failed":e.getMessage()));}finally{if(c!=null)c.disconnect();}});
 }
 public static void generateReply(Context context,String incomingText,Callback callback){
  EXECUTOR.execute(()->{HttpURLConnection c=null;try{
   String token=SecureSessionStore.read(context);if(token.isEmpty())throw new IllegalStateException("Device not paired or session expired");
   c=(HttpURLConnection)new URL(BASE+"chat").openConnection();c.setRequestMethod("POST");c.setConnectTimeout(15000);c.setReadTimeout(25000);c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");c.setRequestProperty("Authorization","Bearer "+token);
   JSONObject m=new JSONObject();m.put("role","user");m.put("content",incomingText.length()>3000?incomingText.substring(0,3000):incomingText);
   JSONArray a=new JSONArray();a.put(m);JSONObject p=new JSONObject();p.put("messages",a);try(OutputStream o=c.getOutputStream()){o.write(p.toString().getBytes(StandardCharsets.UTF_8));}
   int code=c.getResponseCode();String response=read(c,code);if(code<200||code>=300)throw new IllegalStateException("Backend HTTP "+code);
   String reply=new JSONObject(response).optString("reply","").trim();if(reply.isEmpty())throw new IllegalStateException("Empty AI reply");MAIN.post(()->callback.onSuccess(reply));
  }catch(Exception e){MAIN.post(()->callback.onError(e.getMessage()==null?"AI request failed":e.getMessage()));}finally{if(c!=null)c.disconnect();}});
 }
 private static String read(HttpURLConnection c,int code)throws Exception{
  InputStream s=code>=200&&code<300?c.getInputStream():c.getErrorStream();StringBuilder b=new StringBuilder();
  if(s!=null)try(BufferedReader r=new BufferedReader(new InputStreamReader(s,StandardCharsets.UTF_8))){String l;while((l=r.readLine())!=null)b.append(l);}return b.toString();
 }
}