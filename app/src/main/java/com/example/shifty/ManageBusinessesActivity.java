package com.example.shifty;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ManageBusinessesActivity extends AppCompatActivity {

    private RecyclerView rvBusinesses;
    private TextView tvEmptyBusinesses;
    private Button btnCreateNewBusiness;
    private Button btnReturn;

    private final List<Business> businessList = new ArrayList<>();
    private BusinessAdapter adapter;

    private DatabaseReference dbRef;
    private String currentManagerId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_businesses);

        FirebaseConfig.ensureInitialized(this);
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            finish();
            return;
        }
        currentManagerId = user.getUid();
        dbRef = FirebaseDatabase.getInstance(FirebaseConfig.DATABASE_URL).getReference();

        rvBusinesses = findViewById(R.id.rvBusinesses);
        tvEmptyBusinesses = findViewById(R.id.tvEmptyBusinesses);
        btnCreateNewBusiness = findViewById(R.id.btnCreateNewBusiness);
        btnReturn = findViewById(R.id.btnReturn);

        rvBusinesses.setLayoutManager(new LinearLayoutManager(this));
        adapter = new BusinessAdapter(businessList, new BusinessAdapter.OnBusinessClickListener() {
            @Override
            public void onBusinessClick(Business business) {
                // TODO: Open business details & employees management screen here
                Toast.makeText(ManageBusinessesActivity.this,
                        "Opening " + business.getName() + " (coming soon)",
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onBusinessLongClick(Business business) {
                confirmDeleteBusiness(business);
            }
        });
        rvBusinesses.setAdapter(adapter);

        btnCreateNewBusiness.setOnClickListener(v -> {
            Intent intent = new Intent(ManageBusinessesActivity.this, CreateBusinessActivity.class);
            startActivity(intent);
        });

        btnReturn.setOnClickListener(v -> finish());

        loadManagerBusinesses();
    }

    private void loadManagerBusinesses() {
        dbRef.child("businesses")
                .orderByChild("managerId")
                .equalTo(currentManagerId)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        businessList.clear();
                        for (DataSnapshot child : snapshot.getChildren()) {
                            Business biz = child.getValue(Business.class);
                            if (biz != null) {
                                if (biz.getId() == null) {
                                    biz.setId(child.getKey());
                                }
                                businessList.add(biz);
                            }
                        }
                        adapter.notifyDataSetChanged();
                        tvEmptyBusinesses.setVisibility(businessList.isEmpty() ? View.VISIBLE : View.GONE);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(ManageBusinessesActivity.this,
                                "Failed to load businesses: " + error.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void confirmDeleteBusiness(Business business) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Business")
                .setMessage("Delete \"" + business.getName() + "\"? All workers linked to this business will also be removed.")
                .setPositiveButton("Delete", (dialog, which) -> deleteBusinessAndWorkers(business))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteBusinessAndWorkers(Business business) {
        String businessId = business.getId();
        if (businessId == null || businessId.isEmpty()) {
            return;
        }

        // Remove business node and clear workers assigned to this business
        dbRef.child("employees")
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Map<String, Object> updates = new HashMap<>();
                        updates.put("/businesses/" + businessId, null);

                        for (DataSnapshot empSnap : snapshot.getChildren()) {
                            String assignedBusinessId = empSnap.child("businessId").getValue(String.class);
                            if (businessId.equals(assignedBusinessId)) {
                                updates.put("/employees/" + empSnap.getKey() + "/businessId", null);
                            }
                        }

                        dbRef.updateChildren(updates)
                                .addOnSuccessListener(unused -> Toast.makeText(
                                        ManageBusinessesActivity.this,
                                        "Deleted " + business.getName() + " and cleared workers.",
                                        Toast.LENGTH_SHORT).show())
                                .addOnFailureListener(e -> Toast.makeText(
                                        ManageBusinessesActivity.this,
                                        "Failed to delete: " + e.getMessage(),
                                        Toast.LENGTH_SHORT).show());
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(ManageBusinessesActivity.this,
                                "Database error: " + error.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private static class BusinessAdapter extends RecyclerView.Adapter<BusinessAdapter.ViewHolder> {

        interface OnBusinessClickListener {
            void onBusinessClick(Business business);
            void onBusinessLongClick(Business business);
        }

        private final List<Business> items;
        private final OnBusinessClickListener listener;

        BusinessAdapter(List<Business> items, OnBusinessClickListener listener) {
            this.items = items;
            this.listener = listener;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_business, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Business biz = items.get(position);
            holder.tvName.setText(biz.getName() != null ? biz.getName() : "Unnamed Business");
            holder.tvLocation.setText(String.format(Locale.US,
                    "Location: %.4f, %.4f", biz.getLatitude(), biz.getLongitude()));

            holder.itemView.setOnClickListener(v -> listener.onBusinessClick(biz));
            holder.itemView.setOnLongClickListener(v -> {
                listener.onBusinessLongClick(biz);
                return true;
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            final TextView tvName;
            final TextView tvLocation;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tvBusinessName);
                tvLocation = itemView.findViewById(R.id.tvBusinessLocation);
            }
        }
    }
}