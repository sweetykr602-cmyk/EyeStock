package com.sanjeet.eyestock;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private SharedPreferences prefs;
    private TextView tvActiveUser;
    private Button btnManageStaff;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = new DatabaseHelper(this);
        prefs = getSharedPreferences("eyestock_prefs", MODE_PRIVATE);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CAMERA}, 101);
        }

        LinearLayout btnStockIn = findViewById(R.id.cardStockIn);
        LinearLayout btnStockOut = findViewById(R.id.cardStockOut);
        LinearLayout btnStore = findViewById(R.id.cardStore);
        LinearLayout btnSearch = findViewById(R.id.cardSearch);
        btnManageStaff = findViewById(R.id.btnManageStaff);
        Button btnSwitchUser = findViewById(R.id.btnSwitchUser);
        tvActiveUser = findViewById(R.id.tvActiveUser);
        TextView tvOwnerFooter = findViewById(R.id.tvOwnerFooter);

        tvOwnerFooter.setText("Owner: " + DatabaseHelper.OWNER_NAME + " | Mob: " + DatabaseHelper.OWNER_MOBILE);

        btnStockIn.setOnClickListener(v -> startActivity(new Intent(this, StockInActivity.class)));
        btnStockOut.setOnClickListener(v -> startActivity(new Intent(this, StockOutActivity.class)));
        btnStore.setOnClickListener(v -> startActivity(new Intent(this, StoreActivity.class)));
        btnSearch.setOnClickListener(v -> startActivity(new Intent(this, SearchActivity.class)));

        btnManageStaff.setOnClickListener(v -> startActivity(new Intent(this, ManageStaffActivity.class)));
        btnSwitchUser.setOnClickListener(v -> showSwitchUserDialog());

        checkUserStatusAndRefresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkUserStatusAndRefresh();
    }

    private void checkUserStatusAndRefresh() {
        String activeUser = prefs.getString("active_user", DatabaseHelper.OWNER_NAME);
        String status = db.getStaffStatus(activeUser);

        if ("BLOCKED".equals(status)) {
            Intent i = new Intent(this, DeleteAppActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            finish();
            return;
        }

        String role = db.getStaffRole(activeUser);
        tvActiveUser.setText("Active: " + activeUser + " (" + role + ")");

        if ("OWNER".equals(role) || "MANAGER".equals(role)) {
            btnManageStaff.setVisibility(View.VISIBLE);
        } else {
            btnManageStaff.setVisibility(View.GONE);
        }
    }

    private void showSwitchUserDialog() {
        List<String> users = db.getAllStaffNames();
        String[] arr = users.toArray(new String[0]);

        new AlertDialog.Builder(this)
                .setTitle("User / Staff Select Karein")
                .setItems(arr, (dialog, which) -> {
                    String selected = arr[which];
                    String st = db.getStaffStatus(selected);
                    if ("BLOCKED".equals(st)) {
                        prefs.edit().putString("active_user", selected).apply();
                        checkUserStatusAndRefresh();
                        return;
                    }

                    final EditText pinInput = new EditText(this);
                    pinInput.setHint("PIN dalein (default: 1234)");
                    pinInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);

                    new AlertDialog.Builder(this)
                            .setTitle("Login: " + selected)
                            .setView(pinInput)
                            .setPositiveButton("Login", (d, w) -> {
                                String pin = pinInput.getText().toString().trim();
                                if (db.verifyStaffPin(selected, pin)) {
                                    prefs.edit().putString("active_user", selected).apply();
                                    Toast.makeText(this, "Switched to " + selected, Toast.LENGTH_SHORT).show();
                                    checkUserStatusAndRefresh();
                                } else {
                                    Toast.makeText(this, "Galat PIN!", Toast.LENGTH_SHORT).show();
                                }
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                })
                .show();
    }
}
