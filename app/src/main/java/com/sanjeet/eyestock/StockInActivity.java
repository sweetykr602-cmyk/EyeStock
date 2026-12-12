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
                Toast.makeText(this, "Select or add a supplier shop first.", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(this, ScannerActivity.class);
            intent.putExtra("MODE", "IN");
            startActivityForResult(intent, 201);
        });

        btnAddBulk.setOnClickListener(v -> {
            String qtyStr = etBulkQty.getText().toString().trim();
            if (qtyStr.isEmpty()) {
                Toast.makeText(this, "Enter quantity.", Toast.LENGTH_SHORT).show();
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
                Toast.makeText(this, "Select a supplier shop.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (pendingSerials.isEmpty() && pendingBulks.isEmpty()) {
                Toast.makeText(this, "Scan or add items before saving.", Toast.LENGTH_SHORT).show();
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
            Toast.makeText(this, "Inventory receipt saved.", Toast.LENGTH_LONG).show();
            finish();
        });
    }

    private ArrayAdapter<String> createDarkSpinnerAdapter(List<String> items) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.spinner_item_dark, items);
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_dark);
        return adapter;
    }

    private void showAddNewBulkItemDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Add Accessory SKU");
        final EditText input = new EditText(this);
        input.setHint("e.g. 4CH SMPS, Cat6 Roll");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        builder.setView(input);
        builder.setPositiveButton("Save", (d, w) -> {
            String name = input.getText().toString().trim();
            if (!name.isEmpty()) {
                db.addBulkCatalogItem(name);
                loadBulkItems();
                Toast.makeText(this, name + " added to catalog.", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void loadShops() {
        List<String> shops = db.getAllShops();
        spinnerShop.setAdapter(createDarkSpinnerAdapter(shops));
    }

    private void loadBulkItems() {
        List<String> items = db.getAllBulkItemNames();
        spinnerBulkItem.setAdapter(createDarkSpinnerAdapter(items));
    }

    private void showAddShopDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Register Supplier / Shop");
        final EditText input = new EditText(this);
        input.setHint("Enter shop or vendor name");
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
        StringBuilder sb = new StringBuilder("Pending Receipt Queue\n");
        for (String s : pendingSerials) {
            String[] p = s.split("\\|\\|");
            sb.append("• [Serialized] ").append(p[1]).append(" — ").append(p[0]).append("\n");
        }
        for (String b : pendingBulks) {
            String[] p = b.split("\\|\\|");
            sb.append("• [Accessory] ").append(p[0]).append(" × ").append(p[1]).append(" units\n");
        }
        tvInSummary.setText(sb.toString());
    }
}

