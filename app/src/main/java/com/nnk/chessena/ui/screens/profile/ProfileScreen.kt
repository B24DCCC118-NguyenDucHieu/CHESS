package com.nnk.chessena.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nnk.chessena.ChessenaApp
import com.nnk.chessena.data.remote.MatchItem
import com.nnk.chessena.ui.components.Avatar
import com.nnk.chessena.ui.components.PrimaryButton
import com.nnk.chessena.ui.components.SecondaryButton
import com.nnk.chessena.ui.theme.AppColors

@Composable
fun profileViewModel(): ProfileViewModel {
    val app = LocalContext.current.applicationContext as ChessenaApp
    return viewModel { ProfileViewModel(app.repository, app.session) }
}

@Composable
fun ProfileScreen(onLogin: () -> Unit, onSettings: () -> Unit) {
    val vm = profileViewModel()
    val s by vm.state.collectAsState()

    Column(Modifier.fillMaxSize().background(AppColors.Background)) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Hồ sơ", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            if (s.loggedIn) IconButton(onClick = vm::refresh) { Icon(Icons.Filled.Refresh, "Làm mới") }
            IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, "Cài đặt") }
        }

        if (!s.loggedIn) {
            Column(Modifier.padding(24.dp)) {
                Text("Đăng nhập để lưu kết quả, tính Elo và xem lịch sử đấu.", color = AppColors.TextSecondary)
                Spacer(Modifier.height(16.dp))
                PrimaryButton("Đăng nhập", onClick = onLogin)
            }
        } else LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppColors.Surface)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(s.username ?: "?", 64)
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.username ?: "", style = MaterialTheme.typography.titleLarge)
                        s.user?.email?.let { Text(it, color = AppColors.TextSecondary, fontSize = 13.sp) }
                        s.user?.nationality?.let { Text("Quốc tịch: $it", color = AppColors.TextSecondary, fontSize = 13.sp) }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${s.user?.elo ?: "—"}", fontSize = 26.sp, fontWeight = FontWeight.Black, color = AppColors.Gold)
                        Text("Elo", color = AppColors.TextSecondary, fontSize = 12.sp)
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBox("Thắng", s.wins, AppColors.Primary, Modifier.weight(1f))
                    StatBox("Hoà", s.draws, AppColors.TextSecondary, Modifier.weight(1f))
                    StatBox("Thua", s.losses, AppColors.Danger, Modifier.weight(1f))
                }
            }
            item {
                Spacer(Modifier.height(8.dp))
                Text("Lịch sử đấu", style = MaterialTheme.typography.titleLarge)
            }
            if (s.loading && s.history.isEmpty()) item {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AppColors.Primary)
                }
            }
            s.error?.let { item { Text(it, color = AppColors.Danger) } }
            if (!s.loading && s.history.isEmpty() && s.error == null) item {
                Text("Chưa có ván đấu online nào.", color = AppColors.TextSecondary)
            }
            items(s.history, key = { it.id }) { m -> MatchRow(m, s.username) }
            item {
                Spacer(Modifier.height(16.dp))
                SecondaryButton("Đăng xuất", icon = Icons.AutoMirrored.Filled.Logout, onClick = vm::logout)
            }
        }
    }
}

@Composable
private fun StatBox(label: String, value: Int, color: Color, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(AppColors.Surface)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("$value", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = color)
        Text(label, color = AppColors.TextSecondary, fontSize = 13.sp)
    }
}

@Composable
private fun MatchRow(m: MatchItem, me: String?) {
    val iAmWhite = m.playerWhiteUsername.equals(me, ignoreCase = true)
    val opponent = if (iAmWhite) m.playerBlackUsername else m.playerWhiteUsername
    val before = if (iAmWhite) m.whiteEloBefore else m.blackEloBefore
    val after = if (iAmWhite) m.whiteEloAfter else m.blackEloAfter
    val delta = after - before
    val outcome = outcomeFor(m, me)
    val (label, color) = when (outcome) {
        1 -> "Thắng" to AppColors.Primary
        -1 -> "Thua" to AppColors.Danger
        else -> "Hoà" to AppColors.TextSecondary
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(AppColors.Surface)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(color))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("vs $opponent", fontWeight = FontWeight.SemiBold)
            Text(
                "${if (iAmWhite) "Trắng" else "Đen"} • ${m.playedAt.replace('T', ' ').take(16)}",
                color = AppColors.TextSecondary, fontSize = 12.sp,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(label, color = color, fontWeight = FontWeight.Bold)
            Text(
                "$after (${if (delta >= 0) "+" else ""}$delta)",
                color = if (delta >= 0) AppColors.Primary else AppColors.Danger, fontSize = 12.sp,
            )
        }
    }
}
