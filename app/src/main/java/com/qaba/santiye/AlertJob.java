package com.qaba.santiye;
import android.app.job.JobParameters;
import android.app.job.JobService;
public final class AlertJob extends JobService {
 @Override public boolean onStartJob(JobParameters params){new Thread(()->{try{AlertSync.poll(getApplicationContext());}finally{jobFinished(params,false);}},"qaba-alert-job").start();return true;}
 @Override public boolean onStopJob(JobParameters params){return true;}
}
