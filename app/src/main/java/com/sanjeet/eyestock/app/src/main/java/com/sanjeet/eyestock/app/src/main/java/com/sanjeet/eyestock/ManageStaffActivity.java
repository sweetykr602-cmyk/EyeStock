package com.sanjeet.eyestock;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public class ManageStaffActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private EditText etName, etMobile, etPin;
    private Spinner spinnerRole, spinnerTargetUser;
    private TextView tvStaffList;
    private String currentUserRole;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_staff);

        db = new DatabaseHelper(this);
        String activeUser = getSharedPreferences("eyestock_prefs", MODE_PRIVATE)
                .getString("active_user", DatabaseHelper.OWNER_NAME);
        currentUserRole = db.getStaffRole(activeUser);

        if (!"OWNER".equals(currentUserRole) && !"MANAGER".equals(currentUserRole)) {
            Toast.makeText(this, "Sirf Owner ya Manager staff add/block kar sakte hain.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        etName = findViewById(R.id.etStaffName);
        etMobile = findViewById(R.id.etStaffMobile);
        etPin = findViewById(R.id.etStaffPin);
        spinnerRole = findViewById(R.id.spinnerNewRole);
        spinnerTargetUser = findViewById(R.id.spinnerTargetUser);
        tvStaffList = findViewById(R.id.tvStaffList);

        Button btnAdd = findViewById(R.id.btnAddStaff);
        Button btnBlock = findViewById(R.id.btnBlockStaff);
        Button btnUnblock = findViewById(R.id.btnUnblockStaff);

        List<String> roles = new ArrayList<>();
        roles.add("STAFF");
        if ("OWNER".equals(currentUserRole)) {
            roles.add("MANAGER");
        }
        spinnerRole.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, roles));

        refreshUsersUI();

        btnAdd.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String mob = etMobile.getText().toString().trim();
            String pin = etPin.getText().toString().trim();
            String role = spinnerRole.getSelectedItem().toString();

            if (name.isEmpty()) {
                Toast.makeText(this, "Staff ka naam likhein", Toast.LENGTH_SHORT).show();
                return;
            }
            if (pin.isEmpty()) pin = "1234";

            boolean added = db.addStaffMember(name, mob, pin, role);
            if (added) {
                Toast.makeText(this, name + " (" + role + ") add ho gaya!", Toast.LENGTH_SHORT).show();
                etName.setText("");
                etMobile.setText("");
                etPin.setText("");
                refreshUsersUI();
            } else {
                Toast.makeText(this, "Ye naam pehle se maujood hai", Toast.LENGTH_SHORT).show();
            }
        });

        btnBlock.setOnClickListener(v -> {
            if (spinnerTargetUser.getSelectedItem() == null) return;
            String target = spinnerTargetUser.getSelectedItem().toString();
            if ("OWNER".equals(db.getStaffRole(target))) {
                Toast.makeText(this, "Owner ko block nahi kiya ja sakta!", Toast.LENGTH_SHORT).show();
                return;
            }
            db.setStaffStatus(target, "BLOCKED");
            Toast.makeText(this, target + " BLOCK ho gaya. App kholne par Delete App screen dikhegi.", Toast.LENGTH_LONG).show();
            refreshUsersUI();
        });

        btnUnblock.setOnClickListener(v -> {
            if (spinnerTargetUser.getSelectedItem() == null) return;
            String target = spinnerTargetUser.getSelectedItem().toString();
            db.setStaffStatus(target, "ACTIVE");
            Toast.makeText(this, target + " UNBLOCK (ACTIVE) ho gaya!", Toast.LENGTH_SHORT).show();
            refreshUsersUI();
        });
    }

    private void refreshUsersUI() {
        tvStaffList.setText(db.getStaffListFormatted());
        List<String> users = db.getAllStaffNames();
        spinnerTargetUser.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, users));
    }
}
