package com.nnk.chessena.ui.screens.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;

import com.nnk.chessena.R;
import com.nnk.chessena.ui.components.GameWidgets;
import com.nnk.chessena.ui.navigation.BaseActivity;

public class RegisterActivity extends BaseActivity {

    private AuthViewModel vm;
    private boolean finished = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        vm = new ViewModelProvider(this).get(AuthViewModel.class);

        ((TextView) findViewById(R.id.tv_auth_title)).setText(R.string.register_title);
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        EditText etUsername = findViewById(R.id.et_username);
        EditText etEmail = findViewById(R.id.et_email);
        EditText etPassword = findViewById(R.id.et_password);
        EditText etConfirm = findViewById(R.id.et_confirm);
        GameWidgets.latinKeyboard(etUsername, etEmail, etPassword, etConfirm);
        EditText etNationality = findViewById(R.id.et_nationality);
        EditText etBirthYear = findViewById(R.id.et_birth_year);
        TextView tvError = findViewById(R.id.tv_error);
        View progress = findViewById(R.id.progress);
        View btnRegister = findViewById(R.id.btn_register);

        TextWatcher clearError = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                vm.clearError();
            }
        };
        etUsername.addTextChangedListener(clearError);
        etEmail.addTextChangedListener(clearError);
        etPassword.addTextChangedListener(clearError);
        etConfirm.addTextChangedListener(clearError);

        btnRegister.setOnClickListener(v -> vm.register(
                etUsername.getText().toString(),
                etEmail.getText().toString(),
                etPassword.getText().toString(),
                etConfirm.getText().toString(),
                etNationality.getText().toString(),
                etBirthYear.getText().toString()
        ));

        vm.getState().observe(this, s -> {
            progress.setVisibility(s.loading ? View.VISIBLE : View.GONE);
            btnRegister.setVisibility(s.loading ? View.GONE : View.VISIBLE);
            tvError.setVisibility(s.error != null ? View.VISIBLE : View.GONE);
            tvError.setText(s.error);
            if (s.success && !finished) {
                finished = true;
                Intent data = new Intent();
                data.putExtra(LoginActivity.EXTRA_INFO, s.info != null ? s.info : getString(R.string.auth_register_done));
                setResult(RESULT_OK, data);
                finish();
            }
        });
    }
}
