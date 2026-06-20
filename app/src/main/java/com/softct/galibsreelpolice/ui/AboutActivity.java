package com.softct.galibsreelpolice.ui;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.softct.galibsreelpolice.R;

import android.widget.ImageView;
import com.bumptech.glide.Glide;

public class AboutActivity extends AppCompatActivity {


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);

        ImageView ivDev = findViewById(R.id.ivDev);
        Glide.with(this)
                .load(R.drawable.pp)
                .circleCrop()
                .into(ivDev);
    }
}
