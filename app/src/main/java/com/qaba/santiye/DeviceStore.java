package com.qaba.santiye;
import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.HashSet;
import java.util.Set;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class DeviceStore {
 static final String QABA_ENDPOINT="https://qaba-santiye-yonetim.tetherev-0100.chatgpt.site";
 private static final String KEY="qaba_alert_key_v1";
 private final SharedPreferences prefs;
 DeviceStore(Context c){prefs=c.getSharedPreferences("qaba_private",Context.MODE_PRIVATE);}
 static String validEndpoint(String raw){
  try {URI u=new URI(raw.trim());String host=u.getHost();if(!"https".equalsIgnoreCase(u.getScheme())||host==null||!host.endsWith(".chatgpt.site")||u.getPort()!=-1||u.getUserInfo()!=null||u.getQuery()!=null||u.getFragment()!=null||!(u.getPath()==null||u.getPath().isEmpty()||"/".equals(u.getPath())))return "";
   return "https://"+host.toLowerCase();
  }catch(Exception e){return "";}
 }
 String endpoint(){return QABA_ENDPOINT;}
 void setEndpoint(String endpoint){prefs.edit().putString("endpoint",endpoint).apply();}
 private SecretKey key() throws Exception {
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(ks.containsAlias(KEY))return (SecretKey)ks.getKey(KEY,null);
  KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
  gen.init(new KeyGenParameterSpec.Builder(KEY,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());
  return gen.generateKey();
 }
 void pair(String token,long pairedAt) throws Exception {
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());
  String iv=Base64.encodeToString(c.getIV(),Base64.NO_WRAP),encrypted=Base64.encodeToString(c.doFinal(token.getBytes(StandardCharsets.UTF_8)),Base64.NO_WRAP);
  prefs.edit().putString("alert_token",iv+":"+encrypted).putLong("cursor",pairedAt).putStringSet("seen",new HashSet<>()).apply();
 }
 String token(){try{String[] p=prefs.getString("alert_token","").split(":");if(p.length!=2)return "";Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,Base64.decode(p[0],Base64.NO_WRAP)));return new String(c.doFinal(Base64.decode(p[1],Base64.NO_WRAP)),StandardCharsets.UTF_8);}catch(Exception e){return "";}}
 long cursor(){return prefs.getLong("cursor",0);}
 Set<String> seen(){return new HashSet<>(prefs.getStringSet("seen",new HashSet<>()));}
 void savePoll(long cursor,Set<String> seen){prefs.edit().putLong("cursor",cursor).putStringSet("seen",seen).apply();}
 void clearPair(){prefs.edit().remove("alert_token").remove("cursor").remove("seen").apply();}
}
