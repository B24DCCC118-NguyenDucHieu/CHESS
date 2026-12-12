package com.nnk.chessena.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nnk.chessena.R
import com.nnk.chessena.engine.MoveRecord
import com.nnk.chessena.ui.theme.AppColors

/* ------------------------------ Thanh người chơi ------------------------------ */

@Composable
fun PlayerBar(
    name: String,
    subtitle: String?,
    capturedPieces: List<String>,
    clockSeconds: Int?,
    isActive: Boolean,
    isBot: Boolean = false,
    /** Điểm chênh lệch quân so với đối thủ (chỉ hiện khi > 0) */
    advantage: Int = 0,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(AppColors.SurfaceHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(if (isBot) Icons.Filled.SmartToy else Icons.Filled.Person, null, tint = AppColors.TextSecondary)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                subtitle?.let {
                    Spacer(Modifier.width(6.dp))
                    Text(it, color = AppColors.TextSecondary, fontSize = 13.sp)
                }
            }
            CapturedRow(capturedPieces, advantage)
        }
        clockSeconds?.let { ClockBox(it, isActive) }
    }
}

@Composable
private fun CapturedRow(pieces: List<String>, advantage: Int) {
    val order = "qrbnp"
    val sorted = pieces.sortedBy { order.indexOf(it.getOrElse(1) { 'p' }) }
    Row(Modifier.height(18.dp)) {
        sorted.forEach { p ->
            pieceDrawable(p)?.let { Image(painterResource(it), null, Modifier.size(16.dp)) }
        }
        if (advantage > 0) Text(" +$advantage", color = AppColors.TextSecondary, fontSize = 12.sp)
    }
}

/** Tổng giá trị quân (Hậu 9, Xe 5, Tượng/Mã 3, Tốt 1). */
fun materialValue(pieces: List<String>): Int = pieces.sumOf(::pieceValue)

private fun pieceValue(piece: String): Int = when (piece.getOrNull(1)) {
    'q' -> 9
    'r' -> 5
    'b', 'n' -> 3
    'p' -> 1
    else -> 0
}

@Composable
fun ClockBox(seconds: Int, active: Boolean) {
    val low = seconds in 0..20
    Box(
        Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(
                when {
                    active && low -> AppColors.Danger
                    active -> AppColors.ClockActive
                    else -> AppColors.SurfaceHigh
                }
            )
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            formatClock(seconds),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = if (active && !low) Color(0xFF262522) else if (active) Color.White else AppColors.ClockInactive,
        )
    }
}

fun formatClock(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

/* ------------------------------ Danh sách nước đi ------------------------------ */

@Composable
fun MoveList(moves: List<MoveRecord>, modifier: Modifier = Modifier) {
    val state = rememberLazyListState()
    LaunchedEffect(moves.size) { if (moves.isNotEmpty()) state.animateScrollToItem(moves.lastIndex) }
    LazyRow(
        state = state,
        modifier = modifier
            .fillMaxWidth()
            .background(AppColors.Surface)
            .height(34.dp),
        contentPadding = PaddingValues(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        itemsIndexed(moves) { i, m ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (i % 2 == 0) Text("${i / 2 + 1}.", color = AppColors.TextSecondary, fontSize = 13.sp)
                Spacer(Modifier.width(2.dp))
                Text(
                    m.notation,
                    fontSize = 14.sp,
                    fontWeight = if (i == moves.lastIndex) FontWeight.Bold else FontWeight.Normal,
                    color = if (i == moves.lastIndex) Color.White else AppColors.TextSecondary,
                    modifier = if (i == moves.lastIndex) Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(AppColors.SurfaceHigh)
                        .padding(horizontal = 4.dp) else Modifier,
                )
            }
        }
    }
}

/* ------------------------------ Hộp thoại ------------------------------ */

@Composable
fun PromotionDialog(color: Char, onPick: (Char) -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text("Phong cấp tốt") },
        text = {
            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                listOf('q', 'r', 'b', 'n').forEach { t ->
                    pieceDrawable("$color$t")?.let {
                        Image(
                            painterResource(it), null,
                            Modifier
                                .size(60.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(AppColors.SurfaceHigh)
                                .clickable { onPick(t) }
                                .padding(4.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {},
        containerColor = AppColors.Surface,
    )
}

@Composable
fun GameOverDialog(
    title: String,
    message: String,
    onRematch: (() -> Unit)?,
    onExit: () -> Unit,
    rematchLabel: String = "Ván mới",
) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text(title, style = MaterialTheme.typography.headlineMedium) },
        text = { Text(message, color = AppColors.TextSecondary) },
        confirmButton = {
            onRematch?.let {
                Button(onClick = it, colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary)) {
                    Text(rematchLabel)
                }
            }
        },
        dismissButton = { TextButton(onClick = onExit) { Text("Thoát", color = AppColors.TextSecondary) } },
        containerColor = AppColors.Surface,
    )
}

@Composable
fun ConfirmDialog(title: String, message: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm, color = AppColors.Danger) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Huỷ") } },
        containerColor = AppColors.Surface,
    )
}

/* ------------------------------ Nút & trạng thái chung ------------------------------ */

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary, contentColor = Color.White),
    ) {
        icon?.let { Icon(it, null); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge, fontSize = 18.sp)
    }
}

@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = AppColors.SurfaceHigh, contentColor = Color.White),
        border = null,
    ) {
        icon?.let { Icon(it, null); Spacer(Modifier.width(8.dp)) }
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Avatar(letter: String, size: Int = 44) {
    Box(
        Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(AppColors.PrimaryDark)
            .border(2.dp, AppColors.Primary, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(letter.take(1).uppercase(), fontWeight = FontWeight.Bold, fontSize = (size / 2.2).sp)
    }
}

/* ------------------------------ Âm thanh ------------------------------ */

/** Âm thanh đi quân / ăn quân (move.mp3, capture.mp3 từ bản web). */
class SoundPlayer(context: Context) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        ).build()
    private val moveId = pool.load(context, R.raw.move, 1)
    private val captureId = pool.load(context, R.raw.capture, 1)

    fun play(capture: Boolean) {
        pool.play(if (capture) captureId else moveId, 1f, 1f, 1, 0, 1f)
    }

    fun release() = pool.release()
}

@Composable
fun rememberSoundPlayer(): SoundPlayer {
    val context = LocalContext.current
    val player = remember { SoundPlayer(context.applicationContext) }
    DisposableEffect(Unit) { onDispose { player.release() } }
    return player
}
