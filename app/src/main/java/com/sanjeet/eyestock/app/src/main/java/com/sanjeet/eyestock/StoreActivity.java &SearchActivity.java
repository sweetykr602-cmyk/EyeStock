package com.sanjeet.eyestock;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class SearchActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        DatabaseHelper db = new DatabaseHelper(this);
        EditText etQuery = findViewById(R.id.etSearchQuery);
        Button btnBySerial = findViewById(R.id.btnSearchSerial);
        Button btnByCust = findViewById(R.id.btnSearchCustomer);
        TextView tvResult = findViewById(R.id.tvSearchResult);

        btnBySerial.setOnClickListener(v -> {
            String q = etQuery.getText().toString().trim();
            if (!q.isEmpty()) tvResult.setText(db.searchBySerial(q));
        });

        btnByCust.setOnClickListener(v -> {
            String q = etQuery.getText().toString().trim();
            if (!q.isEmpty()) tvResult.setText(db.searchByCustomer(q));
        });
    }
}
