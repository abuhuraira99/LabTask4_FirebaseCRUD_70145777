package com.uol.internshiptracker;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatSpinner;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * One screen for both Create (Scenario 1, steps 3 and 4) and Update
 * (Scenario 2, step 3). Without an APP_ID extra it adds a new application
 * with push() and setValue(); with one it loads that application from
 * Firebase and saves only the changed fields with updateChildren().
 */
public class AddEditActivity extends AppCompatActivity {

    private DatabaseReference applicationsRef;
    private String appId;
    private InternshipApplication original;

    private MaterialToolbar toolbar;
    private TextInputLayout tilCompany;
    private TextInputLayout tilRole;
    private TextInputEditText etCompany;
    private TextInputEditText etRole;
    private TextInputEditText etAppliedOn;
    private TextInputEditText etNotes;
    private AppCompatSpinner spStatus;
    private MaterialButton btnSave;
    private LinearProgressIndicator progress;
    private String[] statuses;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_edit);
        bindViews();
        Ui.padForStatusBar(findViewById(R.id.editHeader));
        Ui.padForNavigationBar(findViewById(R.id.saveBar));

        // users/<uid>/applications, with the uid taken from the signed-in account.
        applicationsRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(user.getUid())
                .child("applications");

        setUpStatusSpinner();
        setUpDatePicker();
        clearErrorWhileTyping(etCompany, tilCompany);
        clearErrorWhileTyping(etRole, tilRole);
        toolbar.setNavigationOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> save());

        // Intent extra (Lab 8): an id means edit mode.
        appId = getIntent().getStringExtra(MainActivity.EXTRA_APP_ID);
        if (appId == null) {
            toolbar.setTitle(R.string.title_add);
            toolbar.setSubtitle(R.string.subtitle_add);
            btnSave.setText(R.string.action_save_application);
            etAppliedOn.setText(Ui.today());
        } else {
            toolbar.setTitle(R.string.title_edit);
            toolbar.setSubtitle(R.string.subtitle_edit);
            btnSave.setText(R.string.action_save_changes);
            loadForEdit();
        }
    }

    private void bindViews() {
        toolbar = findViewById(R.id.toolbar);
        tilCompany = findViewById(R.id.tilCompany);
        tilRole = findViewById(R.id.tilRole);
        etCompany = findViewById(R.id.etCompany);
        etRole = findViewById(R.id.etRole);
        etAppliedOn = findViewById(R.id.etAppliedOn);
        etNotes = findViewById(R.id.etNotes);
        spStatus = findViewById(R.id.spStatus);
        btnSave = findViewById(R.id.btnSave);
        progress = findViewById(R.id.progress);
    }

    /** Spinner with the four statuses from strings.xml. */
    private void setUpStatusSpinner() {
        statuses = getResources().getStringArray(R.array.statuses);
        ArrayAdapter<String> statusAdapter =
                new ArrayAdapter<>(this, R.layout.item_status_selected, statuses);
        statusAdapter.setDropDownViewResource(R.layout.item_status_dropdown);
        spStatus.setAdapter(statusAdapter);
    }

    /** The applied-on date is chosen with a DatePickerDialog, never typed. */
    private void setUpDatePicker() {
        View.OnClickListener open = v -> {
            Calendar cal = Calendar.getInstance();
            String current = text(etAppliedOn);
            if (!current.isEmpty()) {
                try {
                    cal.setTime(Objects.requireNonNull(
                            new SimpleDateFormat(Ui.DATE_PATTERN, Locale.US).parse(current)));
                } catch (ParseException | NullPointerException ignored) {
                    // keep today
                }
            }
            DatePickerDialog dialog = new DatePickerDialog(this,
                    (picker, year, month, day) -> etAppliedOn.setText(String.format(Locale.US,
                            "%04d-%02d-%02d", year, month + 1, day)),
                    cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
            dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
            dialog.show();
        };
        etAppliedOn.setOnClickListener(open);
        ((TextInputLayout) findViewById(R.id.tilAppliedOn)).setStartIconOnClickListener(open);
    }

    /** Edit mode: fill every field from the record stored in Firebase. */
    private void loadForEdit() {
        setBusy(true);
        applicationsRef.child(appId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                setBusy(false);
                original = snapshot.getValue(InternshipApplication.class);
                if (original == null) {
                    Toast.makeText(AddEditActivity.this,
                            R.string.application_missing, Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                etCompany.setText(original.getCompany());
                etRole.setText(original.getRole());
                etAppliedOn.setText(original.getAppliedOn());
                etNotes.setText(original.getNotes());
                spStatus.setSelection(indexOfStatus(original.getStatus()));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                setBusy(false);
                Toast.makeText(AddEditActivity.this, error.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void save() {
        String company = text(etCompany);
        String role = text(etRole);
        String status = (String) spStatus.getSelectedItem();
        String appliedOn = text(etAppliedOn);
        String notes = text(etNotes);

        // Refuse an empty company or role with setError().
        boolean ok = true;
        if (TextUtils.isEmpty(company)) {
            tilCompany.setError(getString(R.string.error_company_empty));
            ok = false;
        }
        if (TextUtils.isEmpty(role)) {
            tilRole.setError(getString(R.string.error_role_empty));
            ok = false;
        }
        if (!ok) {
            (tilCompany.getError() != null ? etCompany : etRole).requestFocus();
            return;
        }
        if (appliedOn.isEmpty()) {
            appliedOn = Ui.today();
        }

        if (appId == null) {
            create(company, role, status, appliedOn, notes);
        } else {
            update(company, role, status, appliedOn, notes);
        }
    }

    /** C: push().getKey() makes the id, child(id).setValue(app) writes the whole record. */
    private void create(String company, String role, String status, String appliedOn, String notes) {
        String id = applicationsRef.push().getKey();
        if (id == null) {
            return;
        }
        InternshipApplication app =
                new InternshipApplication(id, company, role, status, appliedOn, notes);
        setBusy(true);
        applicationsRef.child(id).setValue(app)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, R.string.saved_new, Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    setBusy(false);
                    Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    /**
     * U: only the fields that differ from the stored record go into the map,
     * and child(id).updateChildren(map) changes just those. The id is never
     * replaced and push() is never called, so the same card updates in place.
     */
    private void update(String company, String role, String status, String appliedOn, String notes) {
        if (original == null) {
            return;
        }
        Map<String, Object> changes = new HashMap<>();
        putIfChanged(changes, "company", original.getCompany(), company);
        putIfChanged(changes, "role", original.getRole(), role);
        putIfChanged(changes, "status", original.getStatus(), status);
        putIfChanged(changes, "appliedOn", original.getAppliedOn(), appliedOn);
        putIfChanged(changes, "notes", original.getNotes(), notes);

        if (changes.isEmpty()) {
            Toast.makeText(this, R.string.no_changes, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        setBusy(true);
        applicationsRef.child(appId).updateChildren(changes)
                .addOnSuccessListener(unused -> {
                    Toast.makeText(this, R.string.saved_changes, Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    setBusy(false);
                    Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private static void putIfChanged(Map<String, Object> map, String key, String before, String after) {
        String old = before == null ? "" : before;
        if (!old.equals(after)) {
            map.put(key, after);
        }
    }

    private int indexOfStatus(String status) {
        for (int i = 0; i < statuses.length; i++) {
            if (statuses[i].equals(status)) {
                return i;
            }
        }
        return 0;
    }

    private void setBusy(boolean busy) {
        progress.setVisibility(busy ? View.VISIBLE : View.INVISIBLE);
        btnSave.setEnabled(!busy);
    }

    private static String text(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    private static void clearErrorWhileTyping(TextInputEditText field, TextInputLayout layout) {
        field.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (layout.getError() != null) {
                    layout.setError(null);
                    layout.setErrorEnabled(false);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }
}
