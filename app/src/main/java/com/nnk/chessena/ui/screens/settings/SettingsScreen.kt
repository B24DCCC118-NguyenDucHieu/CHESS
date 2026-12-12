package com.nnk.chessena.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nnk.chessena.BuildConfig
import com.nnk.chessena.ChessenaApp
import com.nnk.chessena.data.local.AppSettings
import com.nnk.chessena.data.local.BoardTheme
import com.nnk.chessena.ui.theme.AppColors
import com.nnk.chessena.ui.theme.colors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as ChessenaApp
    val store = app.settings
    val s by store.settings.collectAsState(initial = AppSettings())
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().background(AppColors.Background)) {
        TopAppBar(
            title = { Text("Cài đặt", fontWeight = FontWeight.Bold) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Surface),
        )
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text("Giao diện bàn cờ", style = MaterialTheme.typography.titleMedium, color = AppColors.TextSecondary)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BoardTheme.entries.forEach { t ->
                    val c = t.colors()
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Column(
                            Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .border(3.dp, if (s.boardTheme == t) AppColors.Primary else Color.Transparent, RoundedCornerShape(6.dp))
                                .clickable { scope.launch { store.setTheme(t) } }
                        ) {
                            repeat(2) { r ->
                                Row { repeat(2) { cc -> Box(Modifier.size(30.dp).background(if ((r + cc) % 2 == 0) c.light else c.dark)) } }
                            }
                        }
                        Text(t.label, fontSize = 11.sp, color = AppColors.TextSecondary, maxLines = 2)
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            ToggleRow("Âm thanh", "Tiếng đi quân và ăn quân", s.sound) { v -> scope.launch { store.setSound(v) } }
            ToggleRow("Hiện toạ độ", "a–h, 1–8 trên bàn cờ", s.showCoordinates) { v -> scope.launch { store.setCoordinates(v) } }
            ToggleRow("Gợi ý nước đi", "Hiện các ô quân có thể đi", s.highlightMoves) { v -> scope.launch { store.setHighlight(v) } }
            Spacer(Modifier.height(24.dp))
            Text("Máy chủ", style = MaterialTheme.typography.titleMedium, color = AppColors.TextSecondary)
            Text("API: ${BuildConfig.API_BASE_URL}", fontSize = 13.sp, color = AppColors.TextSecondary)
            Text("Socket: ${BuildConfig.SOCKET_URL}", fontSize = 13.sp, color = AppColors.TextSecondary)
            Spacer(Modifier.height(8.dp))
            Text("Chessena v${BuildConfig.VERSION_NAME} • Nhóm NNK", fontSize = 13.sp, color = AppColors.TextSecondary)
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(AppColors.Surface)
            .clickable { onChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, fontSize = 13.sp, color = AppColors.TextSecondary)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = AppColors.Primary),
        )
    }
}
