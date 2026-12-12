package com.nnk.chessena.ui.screens.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nnk.chessena.R
import com.nnk.chessena.ui.components.Avatar
import com.nnk.chessena.ui.screens.profile.profileViewModel
import com.nnk.chessena.ui.theme.AppColors

@Composable
fun HomeScreen(
    onPlayOnline: () -> Unit,
    onPlayBot: () -> Unit,
    onPlayLocal: () -> Unit,
    onPuzzle: () -> Unit,
    onLearn: () -> Unit,
    onLogin: () -> Unit,
    onProfile: () -> Unit,
) {
    val vm = profileViewModel()
    val s by vm.state.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.piece_wn), null, Modifier.size(36.dp))
            Spacer(Modifier.width(6.dp))
            Text("CHESSENA", fontSize = 24.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
            if (s.loggedIn) {
                Row(
                    Modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onProfile).padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(s.username ?: "", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Elo ${s.user?.elo ?: "—"}", color = AppColors.Gold, fontSize = 12.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Avatar(s.username ?: "?", 36)
                }
            } else {
                TextButton(onClick = onLogin) { Text("Đăng nhập", color = AppColors.Primary, fontWeight = FontWeight.Bold) }
            }
        }
        Spacer(Modifier.height(20.dp))

        // Thẻ chính: chơi online
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(AppColors.Primary)
                .clickable(onClick = onPlayOnline)
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Bolt, null, tint = Color.White, modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(8.dp))
                Text("Chơi trực tuyến", fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                if (s.loggedIn) "Ghép trận ngẫu nhiên với người chơi khác • Tính Elo"
                else "Đăng nhập để thi đấu với người chơi khác",
                color = Color.White.copy(alpha = 0.9f),
            )
        }
        Spacer(Modifier.height(12.dp))

        HomeTile(Icons.Filled.SmartToy, "Chơi với máy", "5 mức độ • AI negamax", onPlayBot)
        HomeTile(Icons.Filled.Groups, "Hai người chơi", "Chơi chung một điện thoại", onPlayLocal)
        HomeTile(Icons.Filled.Extension, "Câu đố", "Rèn chiến thuật mỗi ngày", onPuzzle)
        HomeTile(Icons.Filled.School, "Học cờ", "Cách đi quân & luật chơi", onLearn)

        if (s.loggedIn && s.history.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text("Thành tích", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStat("Ván đã chơi", s.history.size.toString(), Modifier.weight(1f))
                MiniStat("Thắng", s.wins.toString(), Modifier.weight(1f))
                MiniStat("Tỉ lệ thắng", "${s.wins * 100 / s.history.size}%", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun HomeTile(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(AppColors.Surface)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)).background(AppColors.SurfaceHigh),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = AppColors.Primary, modifier = Modifier.size(28.dp)) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, color = AppColors.TextSecondary, fontSize = 13.sp)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = AppColors.TextSecondary)
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(10.dp)).background(AppColors.Surface).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(label, color = AppColors.TextSecondary, fontSize = 12.sp)
    }
}
