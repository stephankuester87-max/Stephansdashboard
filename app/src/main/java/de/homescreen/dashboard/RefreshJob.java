package de.homescreen.dashboard;

import android.app.job.*;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import java.util.concurrent.*;

public class RefreshJob extends JobService {
    private static final int PERIODIC=101, IMMEDIATE=102;
    static final ExecutorService EXEC=Executors.newSingleThreadExecutor();
    private final ConcurrentHashMap<Integer,Future<?>> tasks=new ConcurrentHashMap<>();
    static void schedule(Context c){
        JobScheduler js=c.getSystemService(JobScheduler.class);
        if(js==null)return;
        ComponentName service=new ComponentName(c,RefreshJob.class);
        if(js.getPendingJob(PERIODIC)==null)js.schedule(new JobInfo.Builder(PERIODIC,service).setPeriodic(15*60*1000L).setPersisted(true).build());
        immediate(c);
    }
    static void immediate(Context c){
        JobScheduler js=c.getSystemService(JobScheduler.class);
        if(js!=null && js.getPendingJob(IMMEDIATE)==null)
            js.schedule(new JobInfo.Builder(IMMEDIATE,new ComponentName(c,RefreshJob.class)).setMinimumLatency(500).setOverrideDeadline(8000).build());
    }
    static void cancel(Context c){JobScheduler js=c.getSystemService(JobScheduler.class);if(js!=null){js.cancel(PERIODIC);js.cancel(IMMEDIATE);}}
    @Override public boolean onStartJob(JobParameters params){
        var context=getApplicationContext();
        Future<?> f=EXEC.submit(()->{
            try {
                CalendarData.refresh(context);
                HealthData.refresh(context,false);
                DashboardWidget.updateAll(context);
                NetworkData.weather(context);
                NetworkData.printer(context);
                DashboardWidget.updateAll(context);
            }finally{tasks.remove(params.getJobId());jobFinished(params,false);}
        });
        tasks.put(params.getJobId(),f);
        return true;
    }
    @Override public boolean onStopJob(JobParameters params){
        Future<?> f=tasks.remove(params.getJobId());if(f!=null)f.cancel(true);return true;
    }
}
