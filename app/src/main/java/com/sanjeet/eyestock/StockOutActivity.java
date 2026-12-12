package com.sanjeet.eyestock;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

public class StockOutActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private EditText etCustName, etCustMobile, etCustAddress, etOutBulkQty;
    private Spinner spinnerOutBulkItem;
    private TextView tvOutSummary;
    private String activeUser;

    private final List<String> outSerials = new ArrayList<>();
    private final List<String> outBulks = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stock_out);

        db = new DatabaseHelper(this);
        activeUser = getSharedPreferences("eyestock_prefs", MODE_PRIVATE)
                .getString("active_user", DatabaseHelper.OWNER_NAME);

        etCustName = findViewById(R.id.etCustName);
        etCustMobile = findViewById(R.id.etCustMobile);
        etCustAddress = findViewById(R.id.etCustAddress);
        spinnerOutBulkItem = findViewById(R.id.spinnerOutBulkItem);
        etOutBulkQty = findViewById(R.id.etOutBulkQty);
        tvOutSummary = findViewById(R.id.tvOutSummary);

        Button btnScanOut = findViewById(R.id.btnStartOutScan);
        Button btnAddBulk = findViewById(R.id.btnAddOutBulk);
        Button btnSaveOut = findViewById(R.id.btnSaveStockOut);

        List<String> items = db.getAllBulkItemNames();
        spinnerOutBulkItem.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, items));

        btnScanOut.setOnClickListener(v -> {
            Intent intent = new Intent(this, ScannerActivity.class);
            intent.putExtra("MODE", "OUT");
            startActivityForResult(intent, 301);
        });

        btnAddBulk.setOnClickListener(v -> {
            String qStr = etOutBulkQty.getText().toString().trim();
            if (qStr.isEmpty()) return;
            int qty = Integer.parseInt(qStr);
            if (qty <= 0) return;
            String item = spinnerOutBulkItem.getSelectedItem().toString();
            outBulks.add(item + "||" + qty);
            etOutBulkQty.setText("");
            refreshSummary();
        });

        btnSaveOut.setOnClickListener(v -> {
            String cName = etCustName.getText().toString().trim();
            String cMob = etCustMobile.getText().toString().trim();
            String cAddr = etCustAddress.getText().toString().trim();

            if (cName.isEmpty()) {
                Toast.makeText(this, "Customer ka naam dalein", Toast.LENGTH_SHORT).show();
                return;
            }
            if (outSerials.isEmpty() && outBulks.isEmpty()) {
                Toast.makeText(this, "Koi product scan ya add karein", Toast.LENGTH_SHORT).show();
                return;
            }

            StringBuilder slip = new StringBuilder();
            slip.append("*EyeStock Dispatch Slip*\n")
                .append("From: ").append(DatabaseHelper.OWNER_NAME)
                .append(" (").append(DatabaseHelper.OWNER_MOBILE).append(")\n")
                .append("Out By: ").append(activeUser).append("\n")
                .append("Date: ").append(DatabaseHelper.getCurrentDate()).append("\n")
                .append("-------------------------\n")
                .append("Customer: ").append(cName).append("\n")
                .append("Mobile: ").append(cMob).append("\n")
                .append("Address: ").append(cAddr).append("\n")
                .append("-------------------------\n");

            for (String entry : outSerials) {
                String[] parts = entry.split("\\|\\|");
                db.markSerialStockOut(parts[0], cName, cMob, cAddr, activeUser);
                slip.append("• ").append(parts[1]).append(" | S/N: ").append(parts[0]).append("\n");
            }
            for (String b : outBulks) {
                String[] parts = b.split("\\|\\|");
                db.addBulkEntry(parts[0], "OUT", Integer.parseInt(parts[1]), cName, cMob, cAddr, activeUser);
                slip.append("• ").append(parts[0]).append(" x ").append(parts[1]).append(" Pcs\n");
            }

            Toast.makeText(this, "Stock Out Save Ho Gaya!", Toast.LENGTH_SHORT).show();

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_TEXT, slip.toString());
            startActivity(Intent.createChooser(shareIntent, "Customer Slip Share Karein"));
            finish();
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 301 && resultCode == RESULT_OK && data != null) {
            ArrayList<String> list = data.getStringArrayListExtra("SCANNED_LIST");
            if (list != null) {
                outSerials.addAll(list);
                refreshSummary();
            }
        }
    }

    private void refreshSummary() {
        StringBuilder sb = new StringBuilder("Customer Items:\n");
        for (String s : outSerials) {
            String[] p = s.split("\\|\\|");
            sb.append("• [Scan] ").append(p[1]).append(" (S/N: ").append(p[0]).append(")\n");
        }
        for (String b : outBulks) {
            String[] p = b.split("\\|\\|");
            sb.append("• [Accessory] ").append(p[0]).append(" x ").append(p[1]).append(" Pcs\n");
        }
        tvOutSummary.setText(sb.toString());
    }
}
