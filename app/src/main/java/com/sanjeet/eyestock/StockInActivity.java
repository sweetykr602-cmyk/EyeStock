package com.sanjeet.eyestock;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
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

public class StockInActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private Spinner spinnerShop, spinnerBulkItem;
    private EditText etBulkQty;
    private TextView tvInSummary;
    private String activeUser;
    private final List<String> pendingSerials = new ArrayList<>();
    private final List<String> pendingBulks = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stock_in);

        db = new DatabaseHelper(this);
        activeUser = getSharedPreferences("eyestock_prefs", MODE_PRIVATE)
                .getString("active_user", DatabaseHelper.OWNER_NAME);

        spinnerShop = findViewById(R.id.spinnerShop);
        spinnerBulkItem = findViewById(R.id.spinnerBulkItem);
        etBulkQty = findViewById(R.id.etBulkQty);
        tvInSummary = findViewById(R.id.tvInSummary);

        Button btnAddShop = findViewById(R.id.btnAddShop);
        Button btnStartScan = findViewById(R.id.btnStartInScan);
        Button btnAddBulk = findViewById(R.id.btnAddInBulk);
        Button btnSaveAll = findViewById(R.id.btnSaveStockIn);

        loadShops();
        loadBulkItems();

        btnAddShop.setOnClickListener(v -> showAddShopDialog());

        btnStartScan.setOnClickListener(v -> {
            if (spinnerShop.getSelectedItem() == null) {
                Toast.makeText(this, "Pehle Shop ka naam add/select karein", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(this, ScannerActivity.class);
            intent.putExtra("MODE", "IN");
            startActivityForResult(intent, 201);
        });

        btnAddBulk.setOnClickListener(v -> {
            String qtyStr = etBulkQty.getText().toString().trim();
            if (qtyStr.isEmpty()) {
                Toast.makeText(this, "Quantity dalein", Toast.LENGTH_SHORT).show();
                return;
            }
            int qty = Integer.parseInt(qtyStr);
            if (qty <= 0) return;
            String item = spinnerBulkItem.getSelectedItem().toString();
            pendingBulks.add(item + "||" + qty);
            etBulkQty.setText("");
            refreshSummary();
        });

        btnAddBulk.setOnLongClickListener(v -> {
            showAddNewBulkItemDialog();
            return true;
        });

        btnSaveAll.setOnClickListener(v -> {
            if (spinnerShop.getSelectedItem() == null) {
                Toast.makeText(this, "Shop select karein", Toast.LENGTH_SHORT).show();
                return;
            }
            if (pendingSerials.isEmpty() && pendingBulks.isEmpty()) {
                Toast.makeText(this, "Koi product scan ya add nahi kiya gaya", Toast.LENGTH_SHORT).show();
                return;
            }
            String shop = spinnerShop.getSelectedItem().toString();
            for (String entry : pendingSerials) {
                String[] parts = entry.split("\\|\\|");
                db.insertSerialStockIn(parts[0], parts[1], shop);
            }
            for (String b : pendingBulks) {
                String[] parts = b.split("\\|\\|");
                db.addBulkEntry(parts[0], "IN", Integer.parseInt(parts[1]), shop, "", "", activeUser);
            }
            Toast.makeText(this, "Stock In successfully save ho gaya!", Toast.LENGTH_LONG).show();
            finish();
        });
    }

    private void showAddNewBulkItemDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Naya Non-Barcode Item Add Karein");
        final EditText input = new EditText(this);
        input.setHint("Jaise: 4CH SMPS, Cat6 Roll");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        builder.setView(input);
        builder.setPositiveButton("Save Item", (d, w) -> {
            String name = input.getText().toString().trim();
            if (!name.isEmpty()) {
                db.addBulkCatalogItem(name);
                loadBulkItems();
                Toast.makeText(this, name + " list mein add ho gaya", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void loadShops() {
        List<String> shops = db.getAllShops();
        spinnerShop.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, shops));
    }

    private void loadBulkItems() {
        List<String> items = db.getAllBulkItemNames();
        spinnerBulkItem.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, items));
    }

    private void showAddShopDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Nayi Shop Add Karein");
        final EditText input = new EditText(this);
        input.setHint("Shop ka naam likhein");
        builder.setView(input);
        builder.setPositiveButton("Add", (d, w) -> {
            String name = input.getText().toString().trim();
            if (!name.isEmpty()) {
                db.addShop(name);
                loadShops();
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 201 && resultCode == RESULT_OK && data != null) {
            ArrayList<String> list = data.getStringArrayListExtra("SCANNED_LIST");
            if (list != null) {
                pendingSerials.addAll(list);
                refreshSummary();
            }
        }
    }

    private void refreshSummary() {
        StringBuilder sb = new StringBuilder("Ready to Save:\n");
        for (String s : pendingSerials) {
            String[] p = s.split("\\|\\|");
            sb.append("• [Scan] ").append(p[1]).append(" (S/N: ").append(p[0]).append(")\n");
        }
        for (String b : pendingBulks) {
            String[] p = b.split("\\|\\|");
            sb.append("• [Accessory] ").append(p[0]).append(" x ").append(p[1]).append(" Pcs\n");
        }
        tvInSummary.setText(sb.toString());
    }
}
