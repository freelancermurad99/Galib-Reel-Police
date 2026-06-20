package com.softct.galibsreelpolice.utils;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.os.Build;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;

import com.softct.galibsreelpolice.R;

import java.util.HashMap;
import java.util.Map;

public class OverlayManager {
    private Context context;
    private WindowManager windowManager;
    private View overlayView;
    private PrefManager prefManager;

    private int currentStage = 0;
    private android.os.Vibrator currentVibrator;
    private String currentPackageName;

    public OverlayManager(Context context) {
        this.context = context;
        this.windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        this.prefManager = new PrefManager(context);
    }
    
    public void showWarning(int stage, String packageName, long usageTodayMillis) {
        if (overlayView != null && currentStage == stage && packageName.equals(currentPackageName)) {
            return; // Already showing this stage for this app
        }

        if (overlayView != null) {
            removeOverlay();
        }

        currentStage = stage;
        currentPackageName = packageName;

        int layoutParamsType;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            layoutParamsType = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
        } else {
            layoutParamsType = WindowManager.LayoutParams.TYPE_PHONE;
        }

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                layoutParamsType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE 
                        | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                        | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED,
                PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.CENTER;

        LayoutInflater inflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        overlayView = inflater.inflate(R.layout.layout_overlay_warning, null);

        TextView tvWarningMsg = overlayView.findViewById(R.id.tvWarningMsg);
        Button btnDismiss = overlayView.findViewById(R.id.btnDismiss);

        String msg = prefManager.getCustomMessage(stage);
        if (msg == null || msg.trim().isEmpty()) {
            msg = "Warning!";
        }
        
        long usageMinutes = usageTodayMillis / 60000;
        
        String finalMsg = msg + "\n\n(আজকে টোটাল এই অ্যাপ ব্যবহার করেছেন: " + usageMinutes + " মিনিট)";
        
        tvWarningMsg.setText(finalMsg);
        
        if (stage == 4) {
            btnDismiss.setText("ফিরে যাও (Blocked)");
        }

        android.widget.ImageView ivWarningGif = overlayView.findViewById(R.id.ivWarningGif);
        androidx.cardview.widget.CardView cvWarningVideo = overlayView.findViewById(R.id.cvWarningVideo);
        android.view.View tvWarningVideo = overlayView.findViewById(R.id.vvWarningVideo); // It's VideoView now
        
        if (stage < 4) {
            ivWarningGif.setVisibility(View.GONE);
            cvWarningVideo.setVisibility(View.VISIBLE);
            
            if (tvWarningVideo instanceof android.widget.VideoView) {
                android.widget.VideoView vv = (android.widget.VideoView) tvWarningVideo;
                android.net.Uri videoUri = android.net.Uri.parse("android.resource://" + context.getPackageName() + "/" + R.raw.time_ses);
                vv.setVideoURI(videoUri);
                vv.setOnPreparedListener(mp -> {
                    mp.setLooping(true);
                    vv.start();
                });
            }
            
            playVibrationOnly(stage);
        } else {
            cvWarningVideo.setVisibility(View.GONE);
            ivWarningGif.setVisibility(View.VISIBLE);
            
            // Load custom GIF if available, else fallback to slap
            String customGifPath = prefManager.getCustomGifPath();
            if (customGifPath != null && !customGifPath.isEmpty()) {
                com.bumptech.glide.Glide.with(context).load(customGifPath).into(ivWarningGif);
            } else {
                com.bumptech.glide.Glide.with(context).load(R.drawable.slap).into(ivWarningGif);
            }
            playMedia(stage);
        }

        btnDismiss.setOnClickListener(v -> {
            removeOverlay();
            if (stage == 4) {
                // Force Break: Send to home screen
                Intent startMain = new Intent(Intent.ACTION_MAIN);
                startMain.addCategory(Intent.CATEGORY_HOME);
                startMain.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(startMain);
                // Block for the rest of the day
                if (currentPackageName != null) {
                    java.util.Calendar calendar = java.util.Calendar.getInstance();
                    calendar.set(java.util.Calendar.HOUR_OF_DAY, 23);
                    calendar.set(java.util.Calendar.MINUTE, 59);
                    calendar.set(java.util.Calendar.SECOND, 59);
                    prefManager.setLastCooldown(currentPackageName, calendar.getTimeInMillis());
                }
            } else {
                if (currentPackageName != null) {
                    int currentCount = prefManager.getWarningCount(currentPackageName);
                    prefManager.setWarningCount(currentPackageName, currentCount + 1);
                    long snoozeMillis = prefManager.getSnoozeTime() * 60 * 1000L;
                    prefManager.setLastCooldown(currentPackageName, System.currentTimeMillis() + snoozeMillis);
                }
            }
        });

        try {
            windowManager.addView(overlayView, params);
            android.view.View videoViewRef = overlayView.findViewById(R.id.vvWarningVideo);
            if (videoViewRef instanceof android.widget.VideoView) {
                android.widget.VideoView vv = (android.widget.VideoView) videoViewRef;
                vv.setZOrderOnTop(true);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    private void playVibrationOnly(int stage) {
        currentVibrator = (android.os.Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        if (currentVibrator != null && currentVibrator.hasVibrator()) {
            if (stage == 2) {
                currentVibrator.vibrate(500); // 0.5 sec
            } else if (stage == 3) {
                long[] pattern = {0, 500, 200, 500}; 
                currentVibrator.vibrate(pattern, -1);
            } else if (stage == 4) {
                long[] pattern = {0, 1000, 500, 1000, 500, 1000}; 
                currentVibrator.vibrate(pattern, -1);
            }
        }
    }
    
    private android.media.MediaPlayer mediaPlayer;
    
    private void playMedia(int stage) {
        currentVibrator = (android.os.Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        if (currentVibrator != null && currentVibrator.hasVibrator()) {
            if (stage == 2) {
                currentVibrator.vibrate(500); // 0.5 sec
            } else if (stage == 3) {
                long[] pattern = {0, 500, 200, 500}; 
                currentVibrator.vibrate(pattern, -1);
            } else if (stage == 4) {
                long[] pattern = {0, 1000, 500, 1000, 500, 1000}; 
                currentVibrator.vibrate(pattern, -1);
            }
        }
        
        try {
            if (mediaPlayer != null) {
                mediaPlayer.release();
            }
            
            String customSoundPath = prefManager.getCustomSoundPath();
            if (customSoundPath != null && !customSoundPath.isEmpty()) {
                android.net.Uri uri = android.net.Uri.parse(customSoundPath);
                mediaPlayer = android.media.MediaPlayer.create(context.getApplicationContext(), uri);
            } else {
                mediaPlayer = android.media.MediaPlayer.create(context.getApplicationContext(), R.raw.slap);
            }
            
            if (mediaPlayer != null) {
                mediaPlayer.setLooping(true); // Loop until dismissed
                mediaPlayer.start();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void removeOverlay() {
        if (overlayView != null) {
            android.view.View vv = overlayView.findViewById(R.id.vvWarningVideo);
            if (vv instanceof android.widget.VideoView) {
                android.widget.VideoView videoView = (android.widget.VideoView) vv;
                if (videoView.isPlaying()) {
                    videoView.stopPlayback();
                }
            }
        }
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                }
            } catch (Exception e) {}
            mediaPlayer.release();
            mediaPlayer = null;
        }
        if (currentVibrator != null) {
            currentVibrator.cancel();
        }
        if (overlayView != null && windowManager != null) {
            try {
                windowManager.removeView(overlayView);
            } catch (Exception e) {
                e.printStackTrace();
            }
            overlayView = null;
            currentStage = 0;
        }
    }
}
