package com.uol.internshiptracker;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.Task;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;

/**
 * Launcher screen (Scenario 1, step 2). A returning student logs in with
 * signInWithEmailAndPassword(), a new student registers with
 * createUserWithEmailAndPassword(). Either way the student lands on
 * MainActivity, whose data lives under their own uid.
 */
public class LoginActivity extends AppCompatActivity {

    static final String PREFS = "login_prefs";
    static final String KEY_EMAIL = "remembered_email";
    static final String KEY_REMEMBER = "remember_email";

    private FirebaseAuth auth;
    private SharedPreferences prefs;

    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private MaterialCheckBox cbRemember;
    private MaterialButton btnLogin;
    private TextView tvCreate;
    private LinearProgressIndicator progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        auth = FirebaseAuth.getInstance();

        // Already signed in on this device: skip the login screen entirely.
        if (auth.getCurrentUser() != null) {
            openMain();
            return;
        }

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);

        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        cbRemember = findViewById(R.id.cbRemember);
        btnLogin = findViewById(R.id.btnLogin);
        tvCreate = findViewById(R.id.tvCreate);
        progress = findViewById(R.id.progress);
        View content = findViewById(R.id.loginContent);
        Ui.padForStatusBar(content);
        Ui.padForNavigationBar(findViewById(R.id.loginScroll));

        // SharedPreferences (Lab 8): fill in the email saved on a previous launch.
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        boolean remember = prefs.getBoolean(KEY_REMEMBER, false);
        cbRemember.setChecked(remember);
        if (remember) {
            etEmail.setText(prefs.getString(KEY_EMAIL, ""));
            etPassword.requestFocus();
        }

        clearErrorWhileTyping(etEmail, tilEmail);
        clearErrorWhileTyping(etPassword, tilPassword);

        btnLogin.setOnClickListener(v -> submit(false));
        tvCreate.setOnClickListener(v -> submit(true));
        etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submit(false);
                return true;
            }
            return false;
        });
    }

    /** Validates the form, then logs in or creates the account. */
    private void submit(boolean createAccount) {
        String email = text(etEmail);
        String password = text(etPassword);
        if (!isValid(email, password)) {
            return;
        }

        setLoading(true);
        Task<AuthResult> task = createAccount
                ? auth.createUserWithEmailAndPassword(email, password)
                : auth.signInWithEmailAndPassword(email, password);

        task.addOnCompleteListener(this, result -> {
            setLoading(false);
            if (result.isSuccessful()) {
                rememberEmail(email);
                Toast.makeText(this,
                        createAccount ? R.string.account_created : R.string.welcome_back,
                        Toast.LENGTH_SHORT).show();
                openMain();
            } else {
                String message = result.getException() != null
                        ? result.getException().getMessage()
                        : getString(R.string.app_name);
                Snackbar.make(findViewById(R.id.loginRoot), message, Snackbar.LENGTH_LONG).show();
            }
        });
    }

    /** setError() on an empty or malformed email and on a short password. */
    private boolean isValid(String email, String password) {
        boolean ok = true;
        if (TextUtils.isEmpty(email)) {
            tilEmail.setError(getString(R.string.error_email_empty));
            ok = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError(getString(R.string.error_email_invalid));
            ok = false;
        }
        if (password.length() < 6) {
            tilPassword.setError(getString(R.string.error_password_short));
            ok = false;
        }
        if (!ok) {
            (tilEmail.getError() != null ? etEmail : etPassword).requestFocus();
        }
        return ok;
    }

    private void rememberEmail(String email) {
        SharedPreferences.Editor editor = prefs.edit();
        if (cbRemember.isChecked()) {
            editor.putBoolean(KEY_REMEMBER, true).putString(KEY_EMAIL, email);
        } else {
            editor.putBoolean(KEY_REMEMBER, false).remove(KEY_EMAIL);
        }
        editor.apply();
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.INVISIBLE);
        btnLogin.setEnabled(!loading);
        tvCreate.setEnabled(!loading);
        tvCreate.setAlpha(loading ? 0.4f : 1f);
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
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
