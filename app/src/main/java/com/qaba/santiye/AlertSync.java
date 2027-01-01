package com.qaba.santiye;
import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Set;
import java.util.HashSet;
final class AlertSync {
 private static final int JOB=7401, NOTIFICATION=7402;
 static final String CHANNEL="qaba_worker_alerts";
 static void schedule(Context c){
  JobScheduler js=(JobScheduler)c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
  if(js==null||new DeviceStore(c).token().isEmpty())return;
  if(js.getPendingJob(JOB)==null)js.schedule(new JobInfo.Builder(JOB,new ComponentName(c,AlertJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPersisted(true).setPeriodic(15*60*1000L).build());
 }
 static void cancel(Context c){JobScheduler j=(JobScheduler)c.getSystemService(Context.JOB_SCHEDULER_SERVICE);if(j!=null)j.cancel(JOB);}
 static boolean permission(Context c){return Build.VERSION.SDK_INT<33||c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED;}
 @android.annotation.SuppressLint("MissingPermission")
 static synchronized void poll(Context context){
  Context c=context.getApplicationContext();DeviceStore store=new DeviceStore(c);String token=store.token();if(token.isEmpty()||!permission(c))return;
  try{
   Api.Result res=Api.call(store.endpoint(),"/api/device-alerts?after="+store.cursor(),null,token);
   if(res.status==401){store.clearPair();cancel(c);return;}if(res.status!=200)return;
   JSONArray events=res.body.optJSONArray("events");if(events==null)return;
   Set<String> seen=store.seen();int fresh=0;for(int i=0;i<events.length();i++){JSONObject e=events.optJSONObject(i);if(e!=null){String id=e.optString("id");if(!id.isEmpty()&&seen.add(id))fresh++;}}
   if(fresh>0){NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);if(nm!=null){nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Usta bildirimleri",NotificationManager.IMPORTANCE_HIGH));
     Intent launch=new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
     PendingIntent pending=PendingIntent.getActivity(c,0,launch,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
     Notification notice=new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.ic_notify).setContentTitle("QABA · Yeni bildirim").setContentText(fresh+" yeni usta bildirimi kontrol bekliyor.").setContentIntent(pending).setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE).build();
     nm.notify(NOTIFICATION,notice);
   }}
   long cursor=res.body.optLong("cursor",store.cursor());if(seen.size()>1000){seen=new HashSet<>();for(int i=0;i<events.length();i++){JSONObject e=events.optJSONObject(i);if(e!=null)seen.add(e.optString("id"));}}store.savePoll(cursor,seen);
  }catch(Exception ignored){/* Connectivity failures retry at the next poll. */}
 }
}
