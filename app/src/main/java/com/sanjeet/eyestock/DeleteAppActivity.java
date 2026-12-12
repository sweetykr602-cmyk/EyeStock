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

        tvMsg.setText("ACCESS REVOKED — DELETE APPLICATION\n\n" +
                "Your operator access has been revoked. Please uninstall this application from your device.\n\n" +
                "Administrator: " + DatabaseHelper.OWNER_NAME + " (" + DatabaseHelper.OWNER_MOBILE + ")");

        btnUninstall.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_DELETE);
            intent.setData(Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        });
    }

    @Override
    public void onBackPressed() {
        moveTaskToBack(true);
    }
}
