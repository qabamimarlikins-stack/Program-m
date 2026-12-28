package com.alperen.santiye;
import android.app.*;
import android.content.*;
import android.os.*;
import org.json.*;
public class ReminderReceiver extends BroadcastReceiver {
 static PendingIntent alarm(Context c,String id,String title){Intent i=new Intent(c,ReminderReceiver.class).setData(android.net.Uri.parse("alperen://alarm/"+id)).putExtra("title",title);return PendingIntent.getBroadcast(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static void sync(Context c,String data)throws Exception{
  JSONArray rows=new JSONArray(data);android.content.SharedPreferences p=c.getSharedPreferences("reminders",0);JSONArray old=new JSONArray(p.getString("list","[]"));AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
  for(int n=0;n<old.length();n++){JSONObject o=old.getJSONObject(n);am.cancel(alarm(c,o.getString("id"),o.optString("title")));}
  for(int n=0;n<rows.length();n++){JSONObject o=rows.getJSONObject(n);long at=o.getLong("time");if(at>System.currentTimeMillis())am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,alarm(c,o.getString("id"),o.optString("title")));}
  p.edit().putString("list",data).apply();
 }
 @Override public void onReceive(Context c,Intent i){
  NotificationManager m=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);if(Build.VERSION.SDK_INT>=26)m.createNotificationChannel(new NotificationChannel("reminders","İZOTER KASA Hatırlatmalar",NotificationManager.IMPORTANCE_HIGH));
  PendingIntent launch=PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(c,"reminders"):new Notification.Builder(c);
  b.setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("İZOTER KASA Hatırlatma").setContentText(i.getStringExtra("title")).setContentIntent(launch).setAutoCancel(true).setDefaults(Notification.DEFAULT_ALL);
  try{m.notify(i.getDataString().hashCode(),b.build());}catch(SecurityException ignored){}
 }
}
