package com.uol.internshiptracker;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The live list (Scenario 2). Reads users/&lt;uid&gt;/applications with
 * addValueEventListener(), so every Create, Update and Delete, whether made
 * in the app or in the Firebase Console, shows up here without a refresh.
 */
public class MainActivity extends AppCompatActivity
        implements ApplicationAdapter.OnApplicationClickListener {

    static final String EXTRA_APP_ID = "APP_ID";

    /** How long UNDO stays on screen. LENGTH_LONG (2.75 s) is too short to react to. */
    private static final int UNDO_WINDOW_MS = 6000;

    private FirebaseAuth auth;
    private DatabaseReference applicationsRef;
    private DatabaseReference connectedRef;
    private ValueEventListener applicationsListener;
    private ValueEventListener connectedListener;

    private final List<InternshipApplication> applications = new ArrayList<>();
    private ApplicationAdapter adapter;

    private View root;
    private RecyclerView recyclerView;
    private View emptyState;
    private CircularProgressIndicator loading;
    private TextView tvCount;
    private TextView tvLive;
    private View liveDot;
    private TextView statApplied;
    private TextView statInterview;
    private TextView statOffer;
    private TextView statRejected;
    private ExtendedFloatingActionButton fabAdd;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        auth = FirebaseAuth.getInstance();
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            // Signed out elsewhere: there is no uid to read from.
            backToLogin();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        bindViews();

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        toolbar.setSubtitle(user.getEmail());
        Ui.padForStatusBar(findViewById(R.id.header));
        Ui.padForNavigationBar(recyclerView);
        Ui.marginForNavigationBar(fabAdd);

        adapter = new ApplicationAdapter(applications, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy > 6 && fabAdd.isExtended()) {
                    fabAdd.shrink();
                } else if (dy < -6 && !fabAdd.isExtended()) {
                    fabAdd.extend();
                }
            }
        });

        fabAdd.setOnClickListener(v -> startActivity(new Intent(this, AddEditActivity.class)));

        // The student's private node, named by their uid and never typed into the code.
        applicationsRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(user.getUid())
                .child("applications");

        attachReadListener();
        attachConnectionListener();
    }

    private void bindViews() {
        root = findViewById(R.id.mainRoot);
        recyclerView = findViewById(R.id.rvApplications);
        emptyState = findViewById(R.id.emptyState);
        loading = findViewById(R.id.loading);
        tvCount = findViewById(R.id.tvCount);
        tvLive = findViewById(R.id.tvLive);
        liveDot = findViewById(R.id.liveDot);
        statApplied = findViewById(R.id.statApplied);
        statInterview = findViewById(R.id.statInterview);
        statOffer = findViewById(R.id.statOffer);
        statRejected = findViewById(R.id.statRejected);
        fabAdd = findViewById(R.id.fabAdd);
    }

    /** R: addValueEventListener() delivers the whole node now and after every change. */
    private void attachReadListener() {
        applicationsListener = new ValueEventListener() {
            @SuppressLint("NotifyDataSetChanged")
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                applications.clear();
                for (DataSnapshot child : snapshot.getChildren()) {
                    InternshipApplication app = child.getValue(InternshipApplication.class);
                    if (app != null) {
                        if (app.getId() == null) {
                            app.setId(child.getKey());
                        }
                        applications.add(app);
                    }
                }
                // push() keys sort by time, so reversing puts the newest first.
                Collections.reverse(applications);
                adapter.notifyDataSetChanged();
                renderSummary();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                loading.setVisibility(View.GONE);
                Snackbar.make(root, error.getMessage(), Snackbar.LENGTH_LONG)
                        .setAnchorView(fabAdd).show();
            }
        };
        applicationsRef.addValueEventListener(applicationsListener);
    }

    /** Shows whether the app is connected to Firebase right now. */
    private void attachConnectionListener() {
        connectedRef = FirebaseDatabase.getInstance().getReference(".info/connected");
        connectedListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Boolean connected = snapshot.getValue(Boolean.class);
                boolean live = connected != null && connected;
                tvLive.setText(live ? R.string.live_from_firebase : R.string.offline);
                liveDot.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(
                        MainActivity.this, live ? R.color.live : R.color.offline)));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };
        connectedRef.addValueEventListener(connectedListener);
    }

    private void renderSummary() {
        loading.setVisibility(View.GONE);
        boolean empty = applications.isEmpty();
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(empty ? View.GONE : View.VISIBLE);
        tvCount.setText(getResources().getQuantityString(
                R.plurals.application_count, applications.size(), applications.size()));

        int applied = 0;
        int interview = 0;
        int offer = 0;
        int rejected = 0;
        for (InternshipApplication app : applications) {
            String s = app.getStatus() == null ? "" : app.getStatus();
            switch (s) {
                case "Interview":
                    interview++;
                    break;
                case "Offer":
                    offer++;
                    break;
                case "Rejected":
                    rejected++;
                    break;
                default:
                    applied++;
                    break;
            }
        }
        statApplied.setText(String.valueOf(applied));
        statInterview.setText(String.valueOf(interview));
        statOffer.setText(String.valueOf(offer));
        statRejected.setText(String.valueOf(rejected));
    }

    /** U: tapping a card sends its id to the edit screen through an Intent extra. */
    @Override
    public void onApplicationClick(InternshipApplication application) {
        Intent intent = new Intent(this, AddEditActivity.class);
        intent.putExtra(EXTRA_APP_ID, application.getId());
        startActivity(intent);
    }

    /** D: long-press asks first, then deletes with a chance to undo. */
    @Override
    public void onApplicationLongClick(InternshipApplication application) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_title)
                .setMessage(getString(R.string.delete_message, application.getCompany()))
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> delete(application))
                .show();
    }

    private void delete(InternshipApplication application) {
        final String id = application.getId();
        applicationsRef.child(id).removeValue()
                .addOnSuccessListener(unused -> Snackbar
                        .make(root, R.string.application_deleted, UNDO_WINDOW_MS)
                        .setAnchorView(fabAdd)
                        .setAction(R.string.action_undo, v ->
                                // UNDO writes the same object back under the same id.
                                applicationsRef.child(id).setValue(application)
                                        .addOnSuccessListener(done -> Toast.makeText(this,
                                                R.string.application_restored, Toast.LENGTH_SHORT).show()))
                        .show())
                .addOnFailureListener(e -> Snackbar
                        .make(root, String.valueOf(e.getMessage()), Snackbar.LENGTH_LONG)
                        .setAnchorView(fabAdd).show());
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_logout) {
            auth.signOut();
            Toast.makeText(this, R.string.logged_out, Toast.LENGTH_SHORT).show();
            backToLogin();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void backToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /** The listeners are removed here so a closed screen stops receiving updates. */
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (applicationsRef != null && applicationsListener != null) {
            applicationsRef.removeEventListener(applicationsListener);
        }
        if (connectedRef != null && connectedListener != null) {
            connectedRef.removeEventListener(connectedListener);
        }
    }
}
