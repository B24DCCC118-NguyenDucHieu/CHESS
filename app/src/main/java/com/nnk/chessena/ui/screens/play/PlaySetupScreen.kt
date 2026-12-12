package com.nnk.chessena.ui.screens.play

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nnk.chessena.R
import com.nnk.chessena.engine.Difficulty
import com.nnk.chessena.ui.components.PrimaryButton
import com.nnk.chessena.ui.theme.AppColors

/** Chọn cấu hình ván đấu (đấu máy hoặc 2 người) trước khi vào bàn cờ. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlaySetupScreen(mode: GameMode, onBack: () -> Unit, onStart: (GameConfig) -> Unit) {
    var difficulty by rememberSaveable { mutableIntStateOf(Difficulty.MEDIUM.ordinal) }
    var color by rememberSaveable { mutableStateOf("w") }
    var minutes by rememberSaveable { mutableIntStateOf(10) }

    Column(Modifier.fillMaxSize().background(AppColors.Background)) {
        TopAppBar(
            title = { Text(if (mode == GameMode.AI) "Chơi với máy" else "Hai người chơi", fontWeight = FontWeight.Bold) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Quay lại") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = AppColors.Surface),
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            if (mode == GameMode.AI) {
                Section("Mức độ")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Difficulty.entries.forEach { d ->
                        Chip(d.label, d.ordinal == difficulty) { difficulty = d.ordinal }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Section("Tôi cầm quân")
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ColorChoice(R.drawable.piece_wk, "Trắng", color == "w") { color = "w" }
                    ColorChoice(R.drawable.piece_bk, "Ngẫu nhiên", color == "r", half = true) { color = "r" }
                    ColorChoice(R.drawable.piece_bk, "Đen", color == "b") { color = "b" }
                }
                Spacer(Modifier.height(20.dp))
            }
            Section("Thời gian mỗi bên")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1 to "1 phút", 3 to "3 phút", 5 to "5 phút", 10 to "10 phút", 30 to "30 phút", 0 to "Không giới hạn").forEach { (m, label) ->
                    Chip(label, minutes == m) { minutes = m }
                }
            }
        }
        PrimaryButton("Bắt đầu", Modifier.padding(16.dp), icon = Icons.Filled.PlayArrow) {
            onStart(GameConfig(mode, Difficulty.entries[difficulty], color[0], minutes))
        }
    }
}

@Composable
private fun Section(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = AppColors.TextSecondary)
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) AppColors.Primary else AppColors.Surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(text, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, color = Color.White)
    }
}

@Composable
private fun ColorChoice(icon: Int, label: String, selected: Boolean, half: Boolean = false, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(76.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (half) AppColors.SurfaceHigh else AppColors.Surface)
                .border(3.dp, if (selected) AppColors.Primary else Color.Transparent, RoundedCornerShape(12.dp))
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (half) Text("?", style = MaterialTheme.typography.headlineMedium)
            else Image(painterResource(icon), label, Modifier.size(56.dp))
        }
        Text(label, color = if (selected) Color.White else AppColors.TextSecondary)
    }
}
