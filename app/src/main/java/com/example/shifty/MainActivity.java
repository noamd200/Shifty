package com.example.shifty;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.Toast;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private final int minPassLen = 6;

    private AutoCompleteTextView actvUserType;
    private TextInputEditText etUsername;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private Button btnLogin;
    private Button btnGoToRegister;

    private FirebaseAuth mAuth;
    private DatabaseReference dbRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize Firebase
        FirebaseConfig.ensureInitialized(this);
        mAuth = FirebaseAuth.getInstance();
        dbRef = FirebaseDatabase.getInstance(FirebaseConfig.DATABASE_URL).getReference();

        // 1. Connect XML views
        actvUserType = findViewById(R.id.actvUserType);
        etUsername = findViewById(R.id.etUsername);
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

    // ==================== LOGIN ====================

    private void handleLogin() {
        String username = getText(etUsername);
        String email = getText(etEmail);
        String password = getText(etPassword);

        // Require at least one of Email or Username
        if (email.isEmpty() && username.isEmpty()) {
            etEmail.setError("Enter either Email or Username");
            etUsername.setError("Enter either Username or Email");
            etEmail.requestFocus();
            return;
        }
        if (!validatePassword(password)) {
            return;
        }

        // Clear any leftover errors
        etEmail.setError(null);
        etUsername.setError(null);
        setButtonsEnabled(false);

        if (!email.isEmpty()) {
            // Email was provided -> verify format and sign in directly
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                setButtonsEnabled(true);
                etEmail.setError("Enter a valid email address");
                etEmail.requestFocus();
                return;
            }
            signInWithEmail(email, password);
        } else {
            // Only Username was provided -> look up the associated email in Firebase
            String usernameKey = sanitizeUsername(username);
            if (usernameKey.isEmpty()) {
                setButtonsEnabled(true);
                etUsername.setError("Username contains invalid characters");
                etUsername.requestFocus();
                return;
            }

            dbRef.child("usernames").child(usernameKey)
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            if (snapshot.exists() && snapshot.getValue() != null) {
                                String foundEmail = snapshot.getValue(String.class);
                                signInWithEmail(foundEmail, password);
                            } else {
                                setButtonsEnabled(true);
                                Toast.makeText(MainActivity.this,
                                        "No account found with that username.",
                                        Toast.LENGTH_SHORT).show();
                            }
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                            setButtonsEnabled(true);
                            Toast.makeText(MainActivity.this,
                                    "Database error: " + error.getMessage(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
        }
    }

    private void signInWithEmail(String email, String password) {
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser firebaseUser = mAuth.getCurrentUser();
                        if (firebaseUser != null) {
                            verifyRoleAndFinishLogin(firebaseUser.getUid());
                        }
                    } else {
                        setButtonsEnabled(true);
                        String message = (task.getException() != null)
                                ? task.getException().getMessage()
                                : "Login failed";
                        Toast.makeText(MainActivity.this,
                                "Login failed: " + message,
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void verifyRoleAndFinishLogin(String uid) {
        dbRef.child("employees").child(uid)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            Employee emp = snapshot.getValue(Employee.class);
                            setButtonsEnabled(true);
                            String name = (emp != null && emp.getUserName() != null) ? emp.getUserName() : "Employee";
                            Toast.makeText(MainActivity.this,
                                    "Logged in as Employee: " + name,
                                    Toast.LENGTH_LONG).show();
                            // TODO: Open Employee Dashboard Activity here
                        } else {
                            dbRef.child("managers").child(uid)
                                    .addListenerForSingleValueEvent(new ValueEventListener() {
                                        @Override
                                        public void onDataChange(@NonNull DataSnapshot mgrSnap) {
                                            setButtonsEnabled(true);
                                            if (mgrSnap.exists()) {
                                                Manager mgr = mgrSnap.getValue(Manager.class);
                                                String name = (mgr != null && mgr.getUserName() != null && !mgr.getUserName().isEmpty())
                                                        ? mgr.getUserName()
                                                        : "Manager";
                                                Toast.makeText(MainActivity.this,
                                                        "Logged in as Manager: " + name,
                                                        Toast.LENGTH_SHORT).show();
                                                openManagerActivity(name);

                                            } else {
                                                Toast.makeText(MainActivity.this,
                                                        "Account authenticated, but profile data was not found.",
                                                        Toast.LENGTH_LONG).show();
                                            }
                                        }

                                        @Override
                                        public void onCancelled(@NonNull DatabaseError error) {
                                            setButtonsEnabled(true);
                                            Toast.makeText(MainActivity.this,
                                                    "Database error: " + error.getMessage(),
                                                    Toast.LENGTH_SHORT).show();
                                        }
                                    });
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        setButtonsEnabled(true);
                        Toast.makeText(MainActivity.this,
                                "Database error: " + error.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // ==================== REGISTER ====================

    private void handleRegister() {
        String userType = actvUserType.getText().toString().trim();
        String username = getText(etUsername);
        String email = getText(etEmail);
        String password = getText(etPassword);

        // Both Username and Email are required to create an account
        if (username.isEmpty()) {
            etUsername.setError("Username is required to create an account");
            etUsername.requestFocus();
            return;
        }
        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Enter a valid email address");
            etEmail.requestFocus();
            return;
        }
        if (!validatePassword(password)) {
            return;
        }

        String usernameKey = sanitizeUsername(username);
        if (usernameKey.isEmpty()) {
            etUsername.setError("Username contains invalid characters");
            etUsername.requestFocus();
            return;
        }

        setButtonsEnabled(false);

        // Step 1: Check if username is already taken
        dbRef.child("usernames").child(usernameKey)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            setButtonsEnabled(true);
                            etUsername.setError("Username is already taken");
                            etUsername.requestFocus();
                            Toast.makeText(MainActivity.this,
                                    "That username is already in use. Choose another.",
                                    Toast.LENGTH_SHORT).show();
                        } else {
                            // Step 2: Create Firebase Auth account
                            createFirebaseAccount(userType, username, usernameKey, email, password);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        setButtonsEnabled(true);
                        Toast.makeText(MainActivity.this,
                                "Database error: " + error.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void createFirebaseAccount(String userType, String username, String usernameKey,
                                       String email, String password) {
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser firebaseUser = mAuth.getCurrentUser();
                        if (firebaseUser == null) {
                            setButtonsEnabled(true);
                            Toast.makeText(MainActivity.this,
                                    "Account created, but failed to retrieve user ID.",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        String uid = firebaseUser.getUid();

                        dbRef.child("usernames").child(usernameKey).setValue(email);

                        if (userType.equalsIgnoreCase("Manager")) {
                            Manager manager = new Manager(uid, username, email, "", 0.0, 0.0, 100.0);
                            dbRef.child("managers").child(uid).setValue(manager)
                                    .addOnCompleteListener(saveTask -> onProfileSaved(saveTask.isSuccessful(), "Manager", username));
                        } else {
                            Employee employee = new Employee(uid, username, email, 0.0, new ArrayList<>());
                            dbRef.child("employees").child(uid).setValue(employee)
                                    .addOnCompleteListener(saveTask -> onProfileSaved(saveTask.isSuccessful(), "Employee", username));
                        }
                    } else {
                        setButtonsEnabled(true);
                        if (task.getException() instanceof FirebaseAuthUserCollisionException) {
                            etEmail.setError("Email is already registered");
                            etEmail.requestFocus();
                            Toast.makeText(MainActivity.this,
                                    "An account with this email already exists.",
                                    Toast.LENGTH_LONG).show();
                        } else {
                            String message = (task.getException() != null)
                                    ? task.getException().getMessage()
                                    : "Registration failed";
                            Toast.makeText(MainActivity.this,
                                    "Registration failed: " + message,
                                    Toast.LENGTH_LONG).show();
                        }
                    }
                });
    }

    private void onProfileSaved(boolean success, String role, String username) {
        setButtonsEnabled(true);
        if (success) {
            Toast.makeText(MainActivity.this,
                    role + " account created for " + username + "!",
                    Toast.LENGTH_SHORT).show();
            if ("Manager".equalsIgnoreCase(role)) {
                openManagerActivity(username);
            }
        } else {
            Toast.makeText(MainActivity.this,
                    "Auth created, but failed to save profile details to database.",
                    Toast.LENGTH_LONG).show();
        }
    }

    // ==================== HELPERS ====================

    private boolean validatePassword(String password) {
        if (password.isEmpty()) {
            etPassword.setError("Password is required");
            etPassword.requestFocus();
            return false;
        }
        if (password.length() < minPassLen) {
            etPassword.setError("Password must be at least " + minPassLen + " characters");
            etPassword.requestFocus();
            return false;
        }
        return true;
    }

    private void setButtonsEnabled(boolean enabled) {
        btnLogin.setEnabled(enabled);
        btnGoToRegister.setEnabled(enabled);
    }

    private String sanitizeUsername(String username) {
        return username.trim().toLowerCase(Locale.ROOT).replaceAll("[.#$\\[\\]]", "");
    }

    private String getText(TextInputEditText editText) {
        return editText.getText() != null ? editText.getText().toString().trim() : "";
    }


    private void openManagerActivity(String managerName) {
        Intent intent = new Intent(MainActivity.this, ManagerActivity.class);
        intent.putExtra(ManagerActivity.EXTRA_MANAGER_NAME, managerName);
        startActivity(intent);
        finish();
    }
}