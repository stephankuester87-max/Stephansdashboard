package de.homescreen.dashboard;

import android.content.Context;
import android.content.pm.PackageManager;
import android.health.connect.AggregateRecordsRequest;
import android.health.connect.AggregateRecordsResponse;
import android.health.connect.HealthConnectException;
import android.health.connect.HealthConnectManager;
import android.health.connect.ReadRecordsRequestUsingFilters;
import android.health.connect.ReadRecordsResponse;
import android.health.connect.TimeInstantRangeFilter;
import android.health.connect.datatypes.StepsRecord;
import android.health.connect.datatypes.WeightRecord;
import android.os.OutcomeReceiver;
import java.time.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

final class HealthData {
    static boolean granted(Context c, String permission) {
        return c.checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED;
    }
    static void refresh(Context c, boolean foreground) {
        var p=Prefs.get(c);
        boolean steps=granted(c,Prefs.READ_STEPS), weight=granted(c,Prefs.READ_WEIGHT);
        if (!steps) p.edit().remove("steps").remove("steps_day").remove("steps_at").apply();
        if (!weight) p.edit().remove("weight").remove("weight_at").apply();
        if ((!steps && !weight) || (!foreground && !granted(c,Prefs.READ_BACKGROUND))) return;
        HealthConnectManager manager=c.getSystemService(HealthConnectManager.class);
        if(manager==null) return;
        Instant now=Instant.now();
        LocalDate day=LocalDate.now();
        if (steps) {
            try {
                var range = new TimeInstantRangeFilter.Builder()
                    .setStartTime(day.atStartOfDay(ZoneId.systemDefault()).toInstant())
                    .setEndTime(now).build();
                var future=new CompletableFuture<AggregateRecordsResponse<Long>>();
                manager.aggregate(new AggregateRecordsRequest.Builder<Long>(range)
                    .addAggregationType(StepsRecord.STEPS_COUNT_TOTAL).build(),
                    Runnable::run, new OutcomeReceiver<AggregateRecordsResponse<Long>,HealthConnectException>() {
                        public void onResult(AggregateRecordsResponse<Long> result) { future.complete(result); }
                        public void onError(HealthConnectException ex) { future.completeExceptionally(ex); }
                    });
                Long value=future.get(5,TimeUnit.SECONDS).get(StepsRecord.STEPS_COUNT_TOTAL);
                if(value!=null) p.edit().putLong("steps",value).putString("steps_day",day.toString()).putLong("steps_at",now.toEpochMilli()).apply();
                else p.edit().remove("steps").remove("steps_day").remove("steps_at").apply();
            } catch (Exception ex) { /* retain dated cache; never invent a value */ }
        }
        if (weight) {
            try {
                var future=new CompletableFuture<ReadRecordsResponse<WeightRecord>>();
                var range=new TimeInstantRangeFilter.Builder().setStartTime(now.minus(Duration.ofDays(30)))
                    .setEndTime(now).build();
                manager.readRecords(new ReadRecordsRequestUsingFilters.Builder<WeightRecord>(WeightRecord.class)
                    .setTimeRangeFilter(range).setAscending(false).setPageSize(1).build(),
                    Runnable::run,new OutcomeReceiver<ReadRecordsResponse<WeightRecord>,HealthConnectException>() {
                        public void onResult(ReadRecordsResponse<WeightRecord> result) { future.complete(result); }
                        public void onError(HealthConnectException ex) { future.completeExceptionally(ex); }
                    });
                var list=future.get(5,TimeUnit.SECONDS).getRecords();
                if(!list.isEmpty()) {
                    WeightRecord record=list.get(0);
                    double kg=record.getWeight().getInGrams()/1000.0;
                    p.edit().putString("weight",Double.toString(kg)).putLong("weight_at",record.getTime().toEpochMilli()).apply();
                }
            } catch(Exception ex) { /* retain dated cache */ }
        }
    }
}
