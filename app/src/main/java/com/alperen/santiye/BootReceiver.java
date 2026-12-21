package com.alperen.santiye;
import android.content.*;
public class BootReceiver extends BroadcastReceiver {
 @Override public void onReceive(Context c,Intent i){try{ReminderReceiver.sync(c,c.getSharedPreferences("reminders",0).getString("list","[]"));}catch(Exception ignored){}}
}
