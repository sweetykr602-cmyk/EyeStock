package com.sanjeet.eyestock;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 101);
        }

        LinearLayout btnStockIn = findViewById(R.id.cardStockIn);
        LinearLayout btnStockOut = findViewById(R.id.cardStockOut);
        LinearLayout btnStore = findViewById(R.id.cardStore);
        LinearLayout btnSearch = findViewById(R.id.cardSearch);
        TextView tvOwnerFooter = findViewById(R.id.tvOwnerFooter);

        tvOwnerFooter.setText("Owner: " + DatabaseHelper.OWNER_NAME + " | Mob: " + DatabaseHelper.OWNER_MOBILE);

        btnStockIn.setOnClickListener(v -> startActivity(new Intent(this, StockInActivity.class)));
        btnStockOut.setOnClickListener(v -> startActivity(new Intent(this, StockOutActivity.class)));
        btnStore.setOnClickListener(v -> startActivity(new Intent(this, StoreActivity.class)));
        btnSearch.setOnClickListener(v -> startActivity(new Intent(this, SearchActivity.class)));
    }
}
