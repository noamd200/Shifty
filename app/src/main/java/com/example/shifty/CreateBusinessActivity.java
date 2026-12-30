package com.example.shifty;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;
import java.util.Locale;

public class CreateBusinessActivity extends AppCompatActivity implements OnMapReadyCallback {

    private TextInputEditText etBusinessName;
    private TextView tvSelectedCoordinates;
    private Button btnSaveBusiness;
    private Button btnCancelBusiness;

    private GoogleMap googleMap;
    private Marker selectedMarker;
    private LatLng selectedLocation;

    private DatabaseReference dbRef;
    private String currentManagerId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_business);

        FirebaseConfig.ensureInitialized(this);
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            finish();
            return;
        }
        currentManagerId = user.getUid();
        dbRef = FirebaseDatabase.getInstance(FirebaseConfig.DATABASE_URL).getReference();

        etBusinessName = findViewById(R.id.etBusinessName);
        tvSelectedCoordinates = findViewById(R.id.tvSelectedCoordinates);
        btnSaveBusiness = findViewById(R.id.btnSaveBusiness);
        btnCancelBusiness = findViewById(R.id.btnCancelBusiness);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.mapContainer);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        btnSaveBusiness.setOnClickListener(v -> saveBusiness());
        btnCancelBusiness.setOnClickListener(v -> finish());
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;
        googleMap.getUiSettings().setZoomControlsEnabled(true);

        // Default camera position
        LatLng defaultCenter = new LatLng(32.0853, 34.7818);
        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(defaultCenter, 12f));

        googleMap.setOnMapClickListener(this::setSelectedLocation);
    }

    private void setSelectedLocation(LatLng latLng) {
        selectedLocation = latLng;
        if (googleMap == null) {
            return;
        }
        if (selectedMarker == null) {
            selectedMarker = googleMap.addMarker(new MarkerOptions()
                    .position(latLng)
                    .title("Business Location"));
        } else {
            selectedMarker.setPosition(latLng);
        }
        tvSelectedCoordinates.setText(String.format(Locale.US,
                "Selected Location: %.5f, %.5f", latLng.latitude, latLng.longitude));
    }

    private void saveBusiness() {
        String name = etBusinessName.getText() != null
                ? etBusinessName.getText().toString().trim()
                : "";

        if (name.isEmpty()) {
            etBusinessName.setError("Enter a business name");
            etBusinessName.requestFocus();
            return;
        }
        if (selectedLocation == null) {
            Toast.makeText(this, "Tap the map to select a business location.", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSaveBusiness.setEnabled(false);

        String businessId = dbRef.child("businesses").push().getKey();
        if (businessId == null) {
            btnSaveBusiness.setEnabled(true);
            Toast.makeText(this, "Could not generate business ID.", Toast.LENGTH_SHORT).show();
            return;
        }

        Business business = new Business(
                businessId,
                currentManagerId,
                name,
                selectedLocation.latitude,
                selectedLocation.longitude,
                new ArrayList<>()
        );

        dbRef.child("businesses").child(businessId).setValue(business)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, "Business saved!", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    btnSaveBusiness.setEnabled(true);
                    Toast.makeText(this, "Failed to save: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}