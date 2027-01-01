package com.qaba.santiye;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
final class Api {
 static final class Result {int status; JSONObject body; String cookie;}
 static Result call(String endpoint,String path,String post,String token) throws Exception {
  if(DeviceStore.validEndpoint(endpoint).isEmpty()||!path.startsWith("/api/"))throw new IllegalArgumentException();
  HttpURLConnection conn=(HttpURLConnection)new URL(endpoint+path).openConnection();
  conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(12000);conn.setReadTimeout(12000);conn.setRequestProperty("Accept","application/json");conn.setRequestProperty("Cache-Control","no-store");
  if(token!=null&&!token.isEmpty())conn.setRequestProperty("X-QABA-Notification",token);
  if(post!=null){conn.setRequestMethod("POST");conn.setRequestProperty("Content-Type","application/json");conn.setRequestProperty("Origin",endpoint);conn.setDoOutput(true);try(java.io.OutputStream out=conn.getOutputStream()){out.write(post.getBytes(StandardCharsets.UTF_8));}}
  try{Result r=new Result();r.status=conn.getResponseCode();for(java.util.Map.Entry<String,java.util.List<String>> entry:conn.getHeaderFields().entrySet()){if(entry.getKey()!=null&&entry.getKey().equalsIgnoreCase("Set-Cookie"))for(String cookie:entry.getValue())if(cookie.startsWith("__Host-qaba_admin="))r.cookie=cookie;}r.body=new JSONObject();InputStream stream=r.status>=400?conn.getErrorStream():conn.getInputStream();if(stream!=null){try(InputStream in=stream;ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){if(out.size()+n>1024*1024)throw new IllegalStateException("Yanıt çok büyük");out.write(buf,0,n);}try{r.body=new JSONObject(out.toString("UTF-8"));}catch(Exception ignored){}}}return r;}finally{conn.disconnect();}
 }
}
