package com.softct.galibsreelpolice.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.softct.galibsreelpolice.R;
import com.softct.galibsreelpolice.services.AppMonitorService;
import com.softct.galibsreelpolice.utils.PrefManager;

public class MainActivity extends AppCompatActivity {

    private ImageView ivBackground;
    private Button btnToggleService, btnSettings, btnAbout;
    private TextView tvFbTime, tvInstaTime, tvTiktokTime, tvYtTime, tvUsageTime;
    private PrefManager prefManager;


    private android.os.Handler handler;
    private Runnable refreshRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefManager = new PrefManager(this);

        ivBackground = findViewById(R.id.ivBackground);
        btnToggleService = findViewById(R.id.btnToggleService);
        btnSettings = findViewById(R.id.btnSettings);
        btnAbout = findViewById(R.id.btnAbout);
        
        tvFbTime = findViewById(R.id.tvFbTime);
        tvInstaTime = findViewById(R.id.tvInstaTime);
        tvTiktokTime = findViewById(R.id.tvTiktokTime);
        tvYtTime = findViewById(R.id.tvYtTime);
        tvUsageTime = findViewById(R.id.tvUsageTime);

        // Load background image using Glide
        Glide.with(this)
                .load(R.drawable.pp)
                .into(ivBackground);

        checkPermissions();
        
        handler = new android.os.Handler();
        refreshRunnable = new Runnable() {
            @Override
            public void run() {
                updateUI();
                handler.postDelayed(this, 5000); // refresh every 5 seconds
            }
        };

        btnToggleService.setOnClickListener(v -> {
            boolean isRunning = prefManager.isServiceRunning();
            if (isRunning) {
                stopService(new Intent(MainActivity.this, AppMonitorService.class));
                prefManager.setServiceRunning(false);
            } else {
                Intent serviceIntent = new Intent(MainActivity.this, AppMonitorService.class);
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    startForegroundService(serviceIntent);
                } else {
                    startService(serviceIntent);
                }
                prefManager.setServiceRunning(true);
            }
            updateUI();
        });

        btnSettings.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, SettingsActivity.class));
        });

        btnAbout.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, AboutActivity.class));
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(refreshRunnable);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(refreshRunnable);
    }

    private void updateUI() {
        boolean isRunning = prefManager.isServiceRunning();
        btnToggleService.setText(isRunning ? R.string.stop_service : R.string.start_service);
        if (isRunning) {
            btnToggleService.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#F44336"))); // Red
        } else {
            btnToggleService.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#4CAF50"))); // Green
        }
        
        long fb = com.softct.galibsreelpolice.utils.UsageStatsManagerHelper.getAppUsageToday(this, "com.facebook.katana") / 60000;
        long insta = com.softct.galibsreelpolice.utils.UsageStatsManagerHelper.getAppUsageToday(this, "com.instagram.android") / 60000;
        long tiktok = com.softct.galibsreelpolice.utils.UsageStatsManagerHelper.getAppUsageToday(this, "com.zhiliaoapp.musically") / 60000;
        long yt = com.softct.galibsreelpolice.utils.UsageStatsManagerHelper.getAppUsageToday(this, "com.google.android.youtube") / 60000;
        
        long total = fb + insta + tiktok + yt;
        
        if (tvFbTime != null) tvFbTime.setText(fb + " মিন");
        if (tvInstaTime != null) tvInstaTime.setText(insta + " মিন");
        if (tvTiktokTime != null) tvTiktokTime.setText(tiktok + " মিন");
        if (tvYtTime != null) tvYtTime.setText(yt + " মিন");
        if (tvUsageTime != null) tvUsageTime.setText("মোট ব্যবহার (Total): " + total + " মিনিট");
    }

    private void checkPermissions() {
        if (!hasUsageStatsPermission()) {
            startActivity(new Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS));
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION.SDK_INT) {
            if (!android.provider.Settings.canDrawOverlays(this)) {
                Intent intent = new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        android.net.Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            }
        }
    }

    private boolean hasUsageStatsPermission() {
        android.app.AppOpsManager appOps = (android.app.AppOpsManager) getSystemService(android.content.Context.APP_OPS_SERVICE);
        int mode = appOps.checkOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, 
                android.os.Process.myUid(), getPackageName());
        return mode == android.app.AppOpsManager.MODE_ALLOWED;
    }
}
