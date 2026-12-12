package com.sanjeet.eyestock;

import android.app.AlertDialog;
import android.content.Intent;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.zxing.ResultPoint;
import com.journeyapps.barcodescanner.BarcodeCallback;
import com.journeyapps.barcodescanner.BarcodeResult;
import com.journeyapps.barcodescanner.DecoratedBarcodeView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ScannerActivity extends AppCompatActivity {

    private DecoratedBarcodeView barcodeView;
    private TextView tvCount, tvLastScanned;
    private Button btnDone;
    private DatabaseHelper db;
    private String mode; // IN or OUT

    private final Set<String> sessionScanned = new HashSet<>();
    private final ArrayList<String> scannedEntries = new ArrayList<>(); // format: SERIAL||MODEL
    private boolean isDialogOpen = false;
    private ToneGenerator toneGen;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scanner);

        db = new DatabaseHelper(this);
        mode = getIntent().getStringExtra("MODE");
        toneGen = new ToneGenerator(AudioManager.STREAM_MUSIC, 100);

        barcodeView = findViewById(R.id.barcode_scanner);
        tvCount = findViewById(R.id.tvScanCount);
        tvLastScanned = findViewById(R.id.tvLastScanned);
        btnDone = findViewById(R.id.btnScanDone);

        barcodeView.decodeContinuous(new BarcodeCallback() {
            @Override
            public void barcodeResult(BarcodeResult result) {
                if (isDialogOpen || result.getText() == null) return;
                String code = result.getText().trim();
                if (code.isEmpty() || sessionScanned.contains(code)) return;

                handleScannedCode(code);
            }

            @Override
            public void possibleResultPoints(List<ResultPoint> resultPoints) {}
        });

        btnDone.setOnClickListener(v -> {
            Intent data = new Intent();
            data.putStringArrayListExtra("SCANNED_LIST", scannedEntries);
            setResult(RESULT_OK, data);
            finish();
        });
    }

    private void handleScannedCode(String serial) {
        if ("IN".equals(mode)) {
            if (db.serialExists(serial)) {
                Toast.makeText(this, "Duplicate! Ye serial pehle se stock mein hai: " + serial, Toast.LENGTH_SHORT).show();
                sessionScanned.add(serial);
                return;
            }
            String autoModel = db.detectModelBySerial(serial);
            if (autoModel != null) {
                toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 150);
                sessionScanned.add(serial);
                scannedEntries.add(serial + "||" + autoModel);
                updateUI(serial, autoModel);
            } else {
                isDialogOpen = true;
                barcodeView.pause();
                askNewModelForPrefix(serial);
            }
        } else {
            // OUT MODE
            String statusOrModel = db.getSerialStatusForOut(serial);
            if ("NOT_FOUND".equals(statusOrModel)) {
                Toast.makeText(this, "Ye serial stock mein nahi mila: " + serial, Toast.LENGTH_SHORT).show();
                sessionScanned.add(serial);
            } else if ("ALREADY_OUT".equals(statusOrModel)) {
                Toast.makeText(this, "Ye product pehle hi Out ho chuka hai!", Toast.LENGTH_SHORT).show();
                sessionScanned.add(serial);
            } else {
                toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 150);
                sessionScanned.add(serial);
                scannedEntries.add(serial + "||" + statusOrModel);
                updateUI(serial, statusOrModel);
            }
        }
    }

    private void askNewModelForPrefix(String serial) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Naya Model Pehchana Gaya");
        builder.setMessage("Serial: " + serial + "\nIs box ka Product/Model naam likhein (agli baar se ye apne aap detect ho jayega):");

        final EditText input = new EditText(this);
        input.setHint("Jaise: Hikvision 2MP Dome Camera");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        builder.setView(input);
        builder.setCancelable(false);

        builder.setPositiveButton("Save & Continue", (dialog, which) -> {
            String model = input.getText().toString().trim();
            if (model.isEmpty()) model = "CCTV Product";
            db.savePrefixModel(serial, model);
            sessionScanned.add(serial);
            scannedEntries.add(serial + "||" + model);
            updateUI(serial, model);
            isDialogOpen = false;
            barcodeView.resume();
        });

        builder.setNegativeButton("Skip Box", (dialog, which) -> {
            isDialogOpen = false;
            barcodeView.resume();
        });

        builder.show();
    }

    private void updateUI(String serial, String model) {
        tvCount.setText("Total Scanned: " + scannedEntries.size() + " Pcs");
        tvLastScanned.setText("Last: " + model + "\nS/N: " + serial);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!isDialogOpen) barcodeView.resume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        barcodeView.pause();
    }
}
