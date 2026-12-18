package com.nnk.chessena.ui.screens.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.lifecycle.ViewModelProvider;

import com.nnk.chessena.R;
import com.nnk.chessena.ui.components.GameWidgets;
import com.nnk.chessena.ui.navigation.BaseActivity;

public class LoginActivity extends BaseActivity {

    public static final String EXTRA_INFO = "info";

    private AuthViewModel vm;
    private TextView tvInfo;
    private TextView tvError;
    private View progress;
    private View btnLogin;
    private boolean finished = false;

    /** Mở màn đăng ký; đăng ký xong là đã đăng nhập nên đóng luôn màn này. */
    private final ActivityResultLauncher<Intent> registerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    String info = result.getData() != null ? result.getData().getStringExtra(EXTRA_INFO) : null;
                    if (info != null) Toast.makeText(this, info, Toast.LENGTH_LONG).show();
                    finished = true;
                    finish();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        vm = new ViewModelProvider(this).get(AuthViewModel.class);

        ((TextView) findViewById(R.id.tv_auth_title)).setText(R.string.action_login);
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        tvInfo = findViewById(R.id.tv_info);
        tvError = findViewById(R.id.tv_error);
        progress = findViewById(R.id.progress);
        btnLogin = findViewById(R.id.btn_login);
        EditText etUsername = findViewById(R.id.et_username);
        EditText etPassword = findViewById(R.id.et_password);
        GameWidgets.latinKeyboard(etUsername, etPassword);

        showInfo(getIntent().getStringExtra(EXTRA_INFO));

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
        etPassword.addTextChangedListener(clearError);

        btnLogin.setOnClickListener(v ->
                vm.login(etUsername.getText().toString(), etPassword.getText().toString()));
        findViewById(R.id.btn_register).setOnClickListener(v ->
                registerLauncher.launch(new Intent(this, RegisterActivity.class)));

        vm.getState().observe(this, s -> {
            progress.setVisibility(s.loading ? View.VISIBLE : View.GONE);
            btnLogin.setVisibility(s.loading ? View.GONE : View.VISIBLE);
            tvError.setVisibility(s.error != null ? View.VISIBLE : View.GONE);
            tvError.setText(s.error);
            if (s.success && !finished) {
                finished = true;
                finish();
            }
        });
    }

    private void showInfo(String info) {
        tvInfo.setVisibility(info != null ? View.VISIBLE : View.GONE);
        tvInfo.setText(info);
    }
}
