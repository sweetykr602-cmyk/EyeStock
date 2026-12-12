package com.sanjeet.eyestock;

import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class StoreActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_store);

        DatabaseHelper db = new DatabaseHelper(this);
        TextView tvStoreReport = findViewById(R.id.tvStoreReport);
        tvStoreReport.setText(db.getFullStoreReport());
    }
}
