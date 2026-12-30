package com.example.shifty;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;

public class ManagerActivity extends AppCompatActivity {

    public static final String EXTRA_MANAGER_NAME = "extra_manager_name";

    private TextView tvManagerWelcome;
    private Button btnManageBusinessEmployees;
    private Button btnManageSchedule;
    private Button btnWorkOversight;
    private Button btnLogout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manager);

        tvManagerWelcome = findViewById(R.id.tvManagerWelcome);
        btnManageBusinessEmployees = findViewById(R.id.btnManageBusinessEmployees);
        btnManageSchedule = findViewById(R.id.btnManageSchedule);
        btnWorkOversight = findViewById(R.id.btnWorkOversight);
        btnLogout = findViewById(R.id.btnLogout);

        String managerName = getIntent().getStringExtra(EXTRA_MANAGER_NAME);
        if (managerName != null && !managerName.isEmpty()) {
            tvManagerWelcome.setText("Welcome, " + managerName);
        }

        // Placeholder click listeners for now
        btnManageBusinessEmployees.setOnClickListener(v ->
                btnManageBusinessEmployees.setOnClickListener(v -> {
                    Intent intent = new Intent(ManagerActivity.this, ManageBusinessesActivity.class);
                    startActivity(intent);
                })
        );

        btnManageSchedule.setOnClickListener(v ->
                Toast.makeText(this, "Manage Schedule (coming soon)", Toast.LENGTH_SHORT).show()
        );

        btnWorkOversight.setOnClickListener(v ->
                Toast.makeText(this, "Work Oversight (coming soon)", Toast.LENGTH_SHORT).show()
        );

        btnLogout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(ManagerActivity.this, MainActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });
    }
}