package com.erocore.whatsappassistant;
import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
public final class SecureSessionStore {
 private static final String ALIAS="erocore_device_session_key",PREF="assistant_secure",VALUE="encrypted_session";
 private SecureSessionStore(){}
 private static SecretKey key()throws Exception{
  KeyStore s=KeyStore.getInstance("AndroidKeyStore");s.load(null);if(s.containsAlias(ALIAS))return(SecretKey)s.getKey(ALIAS,null);
  KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
  g.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build());return g.generateKey();
 }
 public static void save(Context c,String token)throws Exception{
  Cipher x=Cipher.getInstance("AES/GCM/NoPadding");x.init(Cipher.ENCRYPT_MODE,key());byte[] iv=x.getIV(),enc=x.doFinal(token.getBytes(StandardCharsets.UTF_8)),all=new byte[iv.length+enc.length];
  System.arraycopy(iv,0,all,0,iv.length);System.arraycopy(enc,0,all,iv.length,enc.length);
  c.getSharedPreferences(PREF,0).edit().putString(VALUE,Base64.encodeToString(all,Base64.NO_WRAP)).apply();
 }
 public static String read(Context c)throws Exception{
  String v=c.getSharedPreferences(PREF,0).getString(VALUE,"");if(v.isEmpty())return"";byte[] all=Base64.decode(v,Base64.NO_WRAP),iv=new byte[12],enc=new byte[all.length-12];
  System.arraycopy(all,0,iv,0,12);System.arraycopy(all,12,enc,0,enc.length);Cipher x=Cipher.getInstance("AES/GCM/NoPadding");x.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,iv));return new String(x.doFinal(enc),StandardCharsets.UTF_8);
 }
 public static boolean hasSession(Context c){try{return!read(c).isEmpty();}catch(Exception e){return false;}}
}