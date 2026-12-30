package com.example.shifty;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

public class MainActivity extends AppCompatActivity {

    private int minPassLen = 6;


    private AutoCompleteTextView actvUserType;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private Button btnLogin;
    private Button btnGoToRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 1. Connect XML views
        actvUserType = findViewById(R.id.actvUserType);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnGoToRegister = findViewById(R.id.btnGoToRegister);

        // 2. Populate the Account Type dropdown
        String[] userTypes = new String[]{"Employee", "Manager"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                userTypes
        );
        actvUserType.setAdapter(adapter);
        actvUserType.setText(userTypes[0], false); // Default to "Employee"

        // 3. Button click listeners
        btnLogin.setOnClickListener(v -> handleLogin());
        btnGoToRegister.setOnClickListener(v -> handleRegister());
    }

    private void handleLogin() {
        String userType = actvUserType.getText().toString().trim();
        String email = getText(etEmail);
        String password = getText(etPassword);

        if (!validateInputs(email, password)) {
            return;
        }

        // TODO: Authenticate against Firebase or your User classes
        Toast.makeText(
                this,
                "Logging in as " + userType + ": " + email,
                Toast.LENGTH_SHORT
        ).show();
    }

    private void handleRegister() {
        String userType = actvUserType.getText().toString().trim();
        String email = getText(etEmail);
        String password = getText(etPassword);

        if (!validateInputs(email, password)) {
            return;
        }

        // TODO: Open a RegisterActivity or create the User/Employee/Manager in Firebase
        Toast.makeText(
                this,
                "Creating " + userType + " account for " + email,
                Toast.LENGTH_SHORT
        ).show();
    }

    private boolean validateInputs(String email, String password) {
        if (email.isEmpty()) {
            etEmail.setError("Email is required");
            etEmail.requestFocus();
            return false;
        }
        if (password.isEmpty()) {
            etPassword.setError("Password is required");
            etPassword.requestFocus();
            return false;
        }
        if (password.length() < minPassLen) {
            etPassword.setError("Password must be at least" + minPassLen + "characters");
            etPassword.requestFocus();
            return false;
        }
        return true;
    }

    private String getText(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }
}