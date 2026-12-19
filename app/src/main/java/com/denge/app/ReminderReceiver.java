package com.denge.app;

import android.app.*;
import android.content.*;
import android.os.Build;
import org.json.*;

public class ReminderReceiver extends BroadcastReceiver {
    private static final String CHANNEL="denge_reminders";
    static void createChannel(Context c) {
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        NotificationChannel channel=new NotificationChannel(CHANNEL,"Denge hatırlatmaları",NotificationManager.IMPORTANCE_HIGH);
        channel.setSound(android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION),
            new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION).build());
        channel.enableVibration(true);
        nm.createNotificationChannel(channel);
    }
    static PendingIntent alarm(Context c,int id,String title) {
        Intent i=new Intent(c,ReminderReceiver.class);
        i.putExtra("id",id);i.putExtra("title",title);
        return PendingIntent.getBroadcast(c,id,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    static synchronized int replaceSchedule(Context c,JSONArray data) throws JSONException {
        AlarmManager am=c.getSystemService(AlarmManager.class);
        SharedPreferences prefs=c.getSharedPreferences("reminders",Context.MODE_PRIVATE);
        JSONArray old=new JSONArray(prefs.getString("events","[]"));
        for(int i=0;i<old.length();i++) {JSONObject o=old.getJSONObject(i);am.cancel(alarm(c,o.getInt("id"),o.getString("title")));}
        JSONArray future=new JSONArray();
        int count=0;
        for(int i=0;i<data.length();i++){
            JSONObject o=data.getJSONObject(i);
            long at=o.getLong("at");
            if(at<=System.currentTimeMillis())continue;
            int id=o.getInt("id");String title=o.getString("title");
            PendingIntent pi=alarm(c,id,title);
            if (Build.VERSION.SDK_INT<31||am.canScheduleExactAlarms()) {
                try {am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);}
                catch(SecurityException e){am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);}
            } else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi);
            future.put(o);count++;
        }
        prefs.edit().putString("events",future.toString()).apply();return count;
    }
    static void restore(Context c) {
        try {replaceSchedule(c,new JSONArray(c.getSharedPreferences("reminders",Context.MODE_PRIVATE).getString("events","[]")));}catch(Exception ignored){}
    }
    @Override public void onReceive(Context c,Intent intent) {
        createChannel(c);
        String title=intent.getStringExtra("title");if(title==null)return;
        PendingIntent open=PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n=new Notification.Builder(c,CHANNEL).setSmallIcon(android.R.drawable.ic_popup_reminder)
          .setContentTitle("Denge").setContentText(title).setStyle(new Notification.BigTextStyle().bigText(title))
          .setContentIntent(open).setAutoCancel(true).build();
        try {c.getSystemService(NotificationManager.class).notify(intent.getIntExtra("id",0),n);}catch(SecurityException ignored){}
    }
}
