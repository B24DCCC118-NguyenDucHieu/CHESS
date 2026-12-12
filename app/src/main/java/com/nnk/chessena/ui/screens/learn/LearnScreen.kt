package com.nnk.chessena.ui.screens.learn

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nnk.chessena.ChessenaApp
import com.nnk.chessena.data.local.AppSettings
import com.nnk.chessena.engine.ChessEngine
import com.nnk.chessena.engine.EMPTY
import com.nnk.chessena.engine.Square
import com.nnk.chessena.ui.components.ChessBoard
import com.nnk.chessena.ui.components.pieceDrawable
import com.nnk.chessena.ui.theme.AppColors
import com.nnk.chessena.ui.theme.colors

private data class Lesson(val piece: Char, val name: String, val text: String)

private val LESSONS = listOf(
    Lesson('k', "Vua", "Đi 1 ô theo mọi hướng. Có thể nhập thành nếu Vua và Xe chưa di chuyển và giữa chúng không có quân nào. Để Vua bị ăn là thua!"),
    Lesson('q', "Hậu", "Quân mạnh nhất: đi bao nhiêu ô cũng được theo hàng ngang, dọc và đường chéo."),
    Lesson('r', "Xe", "Đi thẳng theo hàng ngang hoặc hàng dọc, không giới hạn số ô."),
    Lesson('b', "Tượng", "Đi chéo không giới hạn số ô, luôn ở trên ô cùng màu."),
    Lesson('n', "Mã", "Đi hình chữ L (2 ô + 1 ô) và là quân duy nhất nhảy qua được quân khác."),
    Lesson('p', "Tốt", "Đi thẳng 1 ô (nước đầu được đi 2 ô), ăn chéo 1 ô. Lên tới hàng cuối thì được phong cấp."),
)

private val RULES = listOf(
    "Mục tiêu" to "Trong Chessena, ván cờ kết thúc khi một bên ăn được Vua của đối phương (giữ nguyên luật của bản web). Khi Vua bị đe doạ, app sẽ báo \"Chiếu!\".",
    "Nhập thành" to "Bấm vào Vua rồi chọn ô cách 2 ô về phía Xe. Xe sẽ tự nhảy sang ô bên cạnh Vua.",
    "Phong cấp" to "Khi Tốt đi tới hàng cuối, chọn Hậu, Xe, Tượng hoặc Mã. Máy luôn chọn Hậu.",
    "Thời gian" to "Mỗi bên có đồng hồ riêng; hết giờ là thua.",
)

/** Trang Học cờ: chọn một quân để xem các ô nó có thể đi (dùng chính getMoves của engine). */
@Composable
fun LearnScreen() {
    val app = LocalContext.current.applicationContext as ChessenaApp
    val settings by app.settings.settings.collectAsState(initial = AppSettings())
    var selected by rememberSaveable { mutableStateOf(0) }
    val lesson = LESSONS[selected]

    val demo = remember(selected) {
        val pos = if (lesson.piece == 'p') Square(6, 4) else Square(4, 3)
        val rows = List(8) { r ->
            List(8) { c ->
                when {
                    r == pos.r && c == pos.c -> "w${lesson.piece}"
                    lesson.piece == 'p' && r == 5 && c == 5 -> "bn" // quân Đen để minh hoạ nước ăn chéo
                    else -> EMPTY
                }
            }
        }
        val e = ChessEngine()
        e.loadPosition(rows, 'w')
        Triple(rows, pos, e.getMoves("w${lesson.piece}", pos.r, pos.c))
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(AppColors.Background)
            .verticalScroll(rememberScrollState())
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.School, null, tint = AppColors.Primary)
            Spacer(Modifier.width(8.dp))
            Text("Học cờ", style = MaterialTheme.typography.headlineMedium)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            LESSONS.forEachIndexed { i, l ->
                Column(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(AppColors.Surface)
                        .border(2.dp, if (i == selected) AppColors.Primary else Color.Transparent, RoundedCornerShape(10.dp))
                        .clickable { selected = i }
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    pieceDrawable("w${l.piece}")?.let { Image(painterResource(it), l.name, Modifier.size(38.dp)) }
                    Text(l.name, fontSize = 12.sp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        ChessBoard(
            board = demo.first,
            colors = settings.boardTheme.colors(),
            selected = demo.second,
            hints = demo.third,
            showCoordinates = settings.showCoordinates,
            enabled = false,
        )
        Column(Modifier.padding(16.dp)) {
            Text(lesson.name, style = MaterialTheme.typography.titleLarge)
            Text(lesson.text, color = AppColors.TextSecondary)
            Spacer(Modifier.height(16.dp))
            Text("Luật chơi trong app", style = MaterialTheme.typography.titleLarge)
            RULES.forEach { (title, body) ->
                Column(
                    Modifier
                        .padding(top = 8.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(AppColors.Surface)
                        .padding(12.dp)
                ) {
                    Text(title, fontWeight = FontWeight.Bold)
                    Text(body, color = AppColors.TextSecondary, fontSize = 14.sp)
                }
            }
        }
    }
}
