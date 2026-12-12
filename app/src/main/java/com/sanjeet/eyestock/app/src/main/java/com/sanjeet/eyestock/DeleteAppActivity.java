package com.sanjeet.eyestock;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class DeleteAppActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_delete_app);

        TextView tvMsg = findViewById(R.id.tvBlockedMsg);
        Button btnUninstall = findViewById(R.id.btnUninstallApp);

        tvMsg.setText("ACCESS REVOKED — DELETE APP\n\n" +
                "Aapka account block kar diya gaya hai. Kripya is app ko phone se delete / uninstall kar dein.\n\n" +
                "Contact: " + DatabaseHelper.OWNER_NAME + " (" + DatabaseHelper.OWNER_MOBILE + ")");

        btnUninstall.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_DELETE);
            intent.setData(Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        });
    }

    @Override
    public void onBackPressed() {
        // Blocked user ko wapas back jaane se rokne ke liye
        moveTaskToBack(true);
    }
}
