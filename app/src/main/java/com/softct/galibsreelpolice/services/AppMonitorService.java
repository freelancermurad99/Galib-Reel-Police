package com.softct.galibsreelpolice.services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;

import androidx.core.app.NotificationCompat;

import com.softct.galibsreelpolice.R;
import com.softct.galibsreelpolice.utils.OverlayManager;
import com.softct.galibsreelpolice.utils.PrefManager;

public class AppMonitorService extends Service {
    
    private static final String CHANNEL_ID = "ReelPoliceMonitorChannel";
    private Handler handler;
    private Runnable monitorRunnable;
    private PrefManager prefManager;

    private OverlayManager overlayManager;
    private long facebookUsageToday = 0; // Example placeholder for actual usage calculation

    private String lastKnownForegroundApp = null;
    private long lastEventQueryTime = 0;
    private long serviceStartTime = 0;

    @Override
    public void onCreate() {
        super.onCreate();
        serviceStartTime = System.currentTimeMillis();
        prefManager = new PrefManager(this);
        overlayManager = new OverlayManager(this);
        createNotificationChannel();
        
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.app_name))
                .setContentText("নজরদারি চলছে...")
                .setSmallIcon(R.mipmap.ic_launcher)
                .build();
                
        startForeground(1, notification);
        
        handler = new Handler();
        monitorRunnable = new Runnable() {
            @Override
            public void run() {
                try {
                    updateServiceUptimeNotification();
                    checkForegroundApp();
                } catch (Exception e) {
                    e.printStackTrace();
                    android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
                    handler.post(() -> android.widget.Toast.makeText(getApplicationContext(), "Error: " + e.getMessage(), android.widget.Toast.LENGTH_LONG).show());
                }
                handler.postDelayed(this, 1000); // Check every second
            }
        };
        handler.post(monitorRunnable);
    }

    private void updateServiceUptimeNotification() {
        long uptimeMillis = System.currentTimeMillis() - serviceStartTime;
        long totalSeconds = uptimeMillis / 1000;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        
        String timeString = String.format(java.util.Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds);
        
        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.app_name))
                .setContentText("নজরদারি চলছে... (" + timeString + ")")
                .setSmallIcon(R.mipmap.ic_launcher)
                .setOnlyAlertOnce(true)
                .build();
                
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(1, notification);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    private void checkForegroundApp() {
        android.app.usage.UsageStatsManager usageStatsManager = (android.app.usage.UsageStatsManager) getSystemService(android.content.Context.USAGE_STATS_SERVICE);
        long endTime = System.currentTimeMillis();
        long startTime = lastEventQueryTime == 0 ? endTime - 1000 * 60 * 60 : lastEventQueryTime; // Look back 1 hr initially, then from last query
        
        android.app.usage.UsageEvents usageEvents = usageStatsManager.queryEvents(startTime, endTime);
        android.app.usage.UsageEvents.Event event = new android.app.usage.UsageEvents.Event();
        
        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event);
            if (event.getEventType() == android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED) {
                lastKnownForegroundApp = event.getPackageName();
            } else if (event.getEventType() == android.app.usage.UsageEvents.Event.ACTIVITY_PAUSED || 
                       event.getEventType() == android.app.usage.UsageEvents.Event.ACTIVITY_STOPPED) {
                if (event.getPackageName() != null && event.getPackageName().equals(lastKnownForegroundApp)) {
                    lastKnownForegroundApp = null;
                }
            }
        }
        lastEventQueryTime = endTime;
        
        String foregroundApp = lastKnownForegroundApp;
        
        if (foregroundApp != null) {
            String appKey = "";
            if (foregroundApp.contains("facebook")) appKey = "facebook";
            else if (foregroundApp.contains("instagram")) appKey = "instagram";
            else if (foregroundApp.contains("tiktok")) appKey = "tiktok";
            else if (foregroundApp.contains("youtube")) appKey = "youtube";
            
            if (!appKey.isEmpty()) {
                long usageToday = com.softct.galibsreelpolice.utils.UsageStatsManagerHelper.getAppUsageToday(this, foregroundApp);
                long limit = prefManager.getAppLimit(appKey);
                
                // Clear warning count if it's a new day (usageToday < limit but we had warnings)
                if (usageToday < limit && prefManager.getWarningCount(appKey) > 0) {
                    prefManager.setWarningCount(appKey, 0);
                    prefManager.setLastCooldown(appKey, 0);
                }
                
                if (usageToday >= limit) {
                    int maxWarnings = prefManager.getMaxWarnings();
                    int warningCount = prefManager.getWarningCount(appKey);
                    long lastCooldown = prefManager.getLastCooldown(appKey);
                    
                    if (warningCount >= maxWarnings) {
                        // Boss Mode Active
                        if (System.currentTimeMillis() < lastCooldown) {
                            // Currently BLOCKED. Always show Boss Mode overlay!
                            overlayManager.showWarning(4, appKey, usageToday);
                        } else {
                            // Block expired! Reset warning count to start fresh.
                            prefManager.setWarningCount(appKey, 0);
                            overlayManager.removeOverlay();
                        }
                    } else {
                        // Regular Warning Stages
                        if (System.currentTimeMillis() > lastCooldown) {
                            // Snooze expired or never set. Show warning.
                            int stage = Math.min(warningCount + 1, 3);
                            overlayManager.showWarning(stage, appKey, usageToday);
                        } else if (System.currentTimeMillis() > lastCooldown - 5000 && System.currentTimeMillis() < lastCooldown - 4000) {
                            // Toast 5 seconds before next warning
                            android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
                            handler.post(() -> android.widget.Toast.makeText(getApplicationContext(), "৫ সেকেন্ড পর পপআপ আসছে!", android.widget.Toast.LENGTH_SHORT).show());
                            overlayManager.removeOverlay();
                        } else {
                            // Currently snoozing, do not show overlay.
                            overlayManager.removeOverlay();
                        }
                    }
                } else if (usageToday >= limit - 20000 && usageToday < limit - 19000) {
                    // Heads up warning 20 seconds before FIRST warning
                    sendHeadsUpWarning(appKey);
                } else if (usageToday >= limit - 5000 && usageToday < limit - 4000) {
                    // Toast 5 seconds before FIRST warning
                    android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
                    handler.post(() -> android.widget.Toast.makeText(getApplicationContext(), "৫ সেকেন্ড পর লিমিট শেষ!", android.widget.Toast.LENGTH_SHORT).show());
                } else {
                    overlayManager.removeOverlay();
                }
            } else {
                overlayManager.removeOverlay();
            }
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (handler != null && monitorRunnable != null) {
            handler.removeCallbacks(monitorRunnable);
        }
        prefManager.setServiceRunning(false);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "Reel Police Monitor",
                    NotificationManager.IMPORTANCE_LOW
            );
            
            NotificationChannel warningChannel = new NotificationChannel(
                    "ReelPoliceWarningChannel",
                    "Reel Police Warnings",
                    NotificationManager.IMPORTANCE_HIGH
            );
            
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(serviceChannel);
                manager.createNotificationChannel(warningChannel);
            }
        }
    }
    
    private void sendHeadsUpWarning(String appName) {
        String capitalizedAppName = appName.substring(0, 1).toUpperCase() + appName.substring(1);
        Notification notification = new NotificationCompat.Builder(this, "ReelPoliceWarningChannel")
                .setContentTitle("Warning!")
                .setContentText(capitalizedAppName + " আর মাত্র ২০ সেকেন্ড বাকি!")
                .setSmallIcon(R.mipmap.ic_launcher)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(Notification.DEFAULT_ALL)
                .setAutoCancel(true)
                .build();
                
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(2, notification);
        }
    }
}
