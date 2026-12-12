package com.nnk.chessena.ui.screens.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nnk.chessena.ChessenaApp
import com.nnk.chessena.R
import com.nnk.chessena.ui.components.PrimaryButton
import com.nnk.chessena.ui.theme.AppColors

@Composable
private fun authViewModel(): AuthViewModel {
    val app = LocalContext.current.applicationContext as ChessenaApp
    return viewModel { AuthViewModel(app.repository) }
}

@Composable
fun LoginScreen(onLoggedIn: () -> Unit, onRegister: () -> Unit, onBack: () -> Unit, registeredInfo: String? = null) {
    val vm = authViewModel()
    val s by vm.state.collectAsState()
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(s.success) { if (s.success) onLoggedIn() }

    AuthScaffold(title = "Đăng nhập", onBack = onBack) {
        registeredInfo?.let { Text(it, color = AppColors.Primary, fontWeight = FontWeight.SemiBold) ; Spacer(Modifier.height(12.dp)) }
        Field(username, { username = it; vm.clearError() }, "Tên đăng nhập")
        PasswordField(password, { password = it; vm.clearError() }, "Mật khẩu")
        s.error?.let { Text(it, color = AppColors.Danger, modifier = Modifier.padding(vertical = 4.dp)) }
        Spacer(Modifier.height(16.dp))
        if (s.loading) CircularProgressIndicator(color = AppColors.Primary)
        else PrimaryButton("Đăng nhập") { vm.login(username, password) }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Chưa có tài khoản?", color = AppColors.TextSecondary)
            TextButton(onClick = onRegister) { Text("Đăng ký ngay", color = AppColors.Primary, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
fun RegisterScreen(onRegistered: (String) -> Unit, onBack: () -> Unit) {
    val vm = authViewModel()
    val s by vm.state.collectAsState()
    var username by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var nationality by rememberSaveable { mutableStateOf("Việt Nam") }
    var birthYear by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(s.success) { if (s.success) onRegistered(s.info ?: "Đăng ký thành công") }

    AuthScaffold(title = "Tạo tài khoản", onBack = onBack) {
        Field(username, { username = it; vm.clearError() }, "Tên đăng nhập")
        Field(email, { email = it; vm.clearError() }, "Email", KeyboardType.Email)
        PasswordField(password, { password = it; vm.clearError() }, "Mật khẩu (≥ 6 ký tự)")
        PasswordField(confirm, { confirm = it; vm.clearError() }, "Nhập lại mật khẩu")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Field(nationality, { nationality = it }, "Quốc tịch", modifier = Modifier.weight(1f))
            Field(birthYear, { birthYear = it.filter(Char::isDigit).take(4) }, "Năm sinh", KeyboardType.Number, Modifier.weight(1f))
        }
        s.error?.let { Text(it, color = AppColors.Danger, modifier = Modifier.padding(vertical = 4.dp)) }
        Spacer(Modifier.height(16.dp))
        if (s.loading) CircularProgressIndicator(color = AppColors.Primary)
        else PrimaryButton("Đăng ký") { vm.register(username, email, password, confirm, nationality, birthYear) }
    }
}

@Composable
private fun AuthScaffold(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại") }
        }
        Image(painterResource(R.drawable.piece_wn), null, Modifier.size(84.dp))
        Text("CHESSENA", fontSize = 30.sp, fontWeight = FontWeight.Black, color = AppColors.TextPrimary)
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = AppColors.TextSecondary)
        Spacer(Modifier.height(24.dp))
        content()
    }
}

@Composable
private fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(10.dp),
        colors = fieldColors(),
        modifier = modifier.padding(vertical = 4.dp),
    )
}

@Composable
private fun PasswordField(value: String, onChange: (String) -> Unit, label: String) {
    var visible by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, "Hiện mật khẩu")
            }
        },
        shape = RoundedCornerShape(10.dp),
        colors = fieldColors(),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    )
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AppColors.Primary,
    focusedLabelColor = AppColors.Primary,
    cursorColor = AppColors.Primary,
    unfocusedContainerColor = AppColors.Surface,
    focusedContainerColor = AppColors.Surface,
)
