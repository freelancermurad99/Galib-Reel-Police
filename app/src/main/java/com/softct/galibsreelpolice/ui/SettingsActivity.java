package com.softct.galibsreelpolice.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.softct.galibsreelpolice.R;
import com.softct.galibsreelpolice.utils.PrefManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class SettingsActivity extends AppCompatActivity {

    private PrefManager prefManager;
    private ActivityResultLauncher<Intent> gifPickerLauncher;
    private ActivityResultLauncher<Intent> soundPickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        prefManager = new PrefManager(this);
        setupPickers();

        EditText etFbLimit = findViewById(R.id.etFbLimit);
        EditText etInstaLimit = findViewById(R.id.etInstaLimit);
        EditText etTiktokLimit = findViewById(R.id.etTiktokLimit);
        EditText etYoutubeLimit = findViewById(R.id.etYoutubeLimit);
        
        EditText etMsgStage1 = findViewById(R.id.etMsgStage1);
        EditText etMsgStage2 = findViewById(R.id.etMsgStage2);
        EditText etMsgStage3 = findViewById(R.id.etMsgStage3);
        EditText etMsgStage4 = findViewById(R.id.etMsgStage4);
        
        Button btnSave = findViewById(R.id.btnSave);
        Button btnUploadMedia = findViewById(R.id.btnUploadMedia);
        Button btnUploadSound = findViewById(R.id.btnUploadSound);

        EditText etMaxWarnings = findViewById(R.id.etMaxWarnings);
        EditText etSnoozeTime = findViewById(R.id.etSnoozeTime);
        
        etFbLimit.setText(String.valueOf(prefManager.getAppLimit("facebook") / 60000));
        etInstaLimit.setText(String.valueOf(prefManager.getAppLimit("instagram") / 60000));
        etTiktokLimit.setText(String.valueOf(prefManager.getAppLimit("tiktok") / 60000));
        etYoutubeLimit.setText(String.valueOf(prefManager.getAppLimit("youtube") / 60000));
        
        etMaxWarnings.setText(String.valueOf(prefManager.getMaxWarnings()));
        etSnoozeTime.setText(String.valueOf(prefManager.getSnoozeTime()));
        
        etMsgStage1.setText(prefManager.getRawCustomMessage(1));
        etMsgStage2.setText(prefManager.getRawCustomMessage(2));
        etMsgStage3.setText(prefManager.getRawCustomMessage(3));
        etMsgStage4.setText(prefManager.getRawCustomMessage(4));

        btnUploadMedia.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/gif");
            gifPickerLauncher.launch(intent);
        });

        if (btnUploadSound != null) {
            btnUploadSound.setOnClickListener(v -> {
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.setType("audio/*");
                soundPickerLauncher.launch(intent);
            });
        }

        btnSave.setOnClickListener(v -> {
            try {
                long fb = Long.parseLong(etFbLimit.getText().toString());
                long insta = Long.parseLong(etInstaLimit.getText().toString());
                long tiktok = Long.parseLong(etTiktokLimit.getText().toString());
                long yt = Long.parseLong(etYoutubeLimit.getText().toString());
                
                int maxWarn = Integer.parseInt(etMaxWarnings.getText().toString());
                int snooze = Integer.parseInt(etSnoozeTime.getText().toString());
                
                prefManager.setAppLimit("facebook", fb * 60000);
                prefManager.setAppLimit("instagram", insta * 60000);
                prefManager.setAppLimit("tiktok", tiktok * 60000);
                prefManager.setAppLimit("youtube", yt * 60000);
                
                prefManager.setMaxWarnings(maxWarn);
                prefManager.setSnoozeTime(snooze);
                
                prefManager.setCustomMessage(1, etMsgStage1.getText().toString());
                prefManager.setCustomMessage(2, etMsgStage2.getText().toString());
                prefManager.setCustomMessage(3, etMsgStage3.getText().toString());
                prefManager.setCustomMessage(4, etMsgStage4.getText().toString());
                
                Toast.makeText(this, "সেটিংস সেভ হয়েছে!", Toast.LENGTH_SHORT).show();
            } catch (NumberFormatException e) {
                Toast.makeText(this, "সঠিক সময় লিখুন!", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupPickers() {
        gifPickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    String path = copyFileToInternalStorage(uri, "custom_warning.gif");
                    if (path != null) {
                        prefManager.setCustomGifPath(path);
                        Toast.makeText(this, "কাস্টম জিফ সেভ হয়েছে!", Toast.LENGTH_SHORT).show();
                    }
                }
            }
        );
        
        soundPickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri uri = result.getData().getData();
                    String path = copyFileToInternalStorage(uri, "custom_warning.mp3");
                    if (path != null) {
                        prefManager.setCustomSoundPath(path);
                        Toast.makeText(this, "কাস্টম সাউন্ড সেভ হয়েছে!", Toast.LENGTH_SHORT).show();
                    }
                }
            }
        );
    }

    private String copyFileToInternalStorage(Uri uri, String newFileName) {
        try {
            File outFile = new File(getFilesDir(), newFileName);
            InputStream is = getContentResolver().openInputStream(uri);
            OutputStream os = new FileOutputStream(outFile);
            byte[] buffer = new byte[1024];
            int length;
            while ((length = is.read(buffer)) > 0) {
                os.write(buffer, 0, length);
            }
            os.close();
            is.close();
            return outFile.getAbsolutePath();
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
