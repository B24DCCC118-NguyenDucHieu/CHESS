package com.nnk.chessena.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.nnk.chessena.R
import com.nnk.chessena.engine.EMPTY
import com.nnk.chessena.engine.Square
import com.nnk.chessena.ui.theme.BoardColors

/** Ảnh quân cờ lấy từ public/images của bản web (wp.png, bk.png...). */
private val PIECE_IDS = listOf(
    "wp" to R.drawable.piece_wp, "wr" to R.drawable.piece_wr, "wn" to R.drawable.piece_wn,
    "wb" to R.drawable.piece_wb, "wq" to R.drawable.piece_wq, "wk" to R.drawable.piece_wk,
    "bp" to R.drawable.piece_bp, "br" to R.drawable.piece_br, "bn" to R.drawable.piece_bn,
    "bb" to R.drawable.piece_bb, "bq" to R.drawable.piece_bq, "bk" to R.drawable.piece_bk,
)

fun pieceDrawable(piece: String): Int? = PIECE_IDS.firstOrNull { it.first == piece }?.second

@Composable
fun rememberPieceImages(): Map<String, ImageBitmap> {
    val result = HashMap<String, ImageBitmap>()
    for ((key, id) in PIECE_IDS) {
        result[key] = ImageBitmap.imageResource(id)
    }
    return result
}

/**
 * Bàn cờ vẽ bằng Compose Canvas (tương tự drawBoard() trên <canvas> của bản web).
 * @param flipped true khi người chơi cầm quân Đen (Đen ở phía dưới).
 */
@Composable
fun ChessBoard(
    board: List<List<String>>,
    colors: BoardColors,
    modifier: Modifier = Modifier,
    flipped: Boolean = false,
    selected: Square? = null,
    hints: List<Square> = emptyList(),
    lastMove: Pair<Square, Square>? = null,
    checkSquare: Square? = null,
    showCoordinates: Boolean = true,
    enabled: Boolean = true,
    onSquareClick: (Square) -> Unit = {},
) {
    val images = rememberPieceImages()
    val textMeasurer = rememberTextMeasurer()
    val onClick by rememberUpdatedState(onSquareClick)
    val isEnabled by rememberUpdatedState(enabled)
    val coordStyleLight = remember(colors) { TextStyle(color = colors.dark, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
    val coordStyleDark = remember(colors) { TextStyle(color = colors.light, fontSize = 10.sp, fontWeight = FontWeight.Bold) }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(flipped) {
                detectTapGestures { pos ->
                    if (!isEnabled) return@detectTapGestures
                    val sq = size.width / 8f
                    val vc = (pos.x / sq).toInt().coerceIn(0, 7)
                    val vr = (pos.y / sq).toInt().coerceIn(0, 7)
                    val r = if (flipped) 7 - vr else vr
                    val c = if (flipped) 7 - vc else vc
                    onClick(Square(r, c))
                }
            }
    ) {
        val sq = size.width / 8f
        fun topLeft(r: Int, c: Int): Offset {
            val vr = if (flipped) 7 - r else r
            val vc = if (flipped) 7 - c else c
            return Offset(vc * sq, vr * sq)
        }
        val cell = Size(sq, sq)

        for (r in 0..7) for (c in 0..7) {
            val light = (r + c) % 2 == 0
            drawRect(if (light) colors.light else colors.dark, topLeft(r, c), cell)
        }
        lastMove?.let { (a, b) ->
            drawRect(colors.lastMove, topLeft(a.r, a.c), cell)
            drawRect(colors.lastMove, topLeft(b.r, b.c), cell)
        }
        selected?.let { drawRect(colors.selected, topLeft(it.r, it.c), cell) }
        checkSquare?.let {
            val tl = topLeft(it.r, it.c)
            drawRect(
                Brush.radialGradient(
                    listOf(Color(0xFFFF2A2A), Color(0x00FF2A2A)),
                    center = Offset(tl.x + sq / 2, tl.y + sq / 2),
                    radius = sq * 0.7f,
                ),
                tl, cell,
            )
        }

        if (showCoordinates) {
            for (i in 0..7) {
                // số hàng ở cột trái, chữ cột ở hàng dưới (theo góc nhìn người chơi)
                val r = if (flipped) 7 - i else i
                val rankLabel = (8 - r).toString()
                val leftCol = if (flipped) 7 else 0
                val tl = topLeft(r, leftCol)
                drawText(textMeasurer, rankLabel, Offset(tl.x + 3f, tl.y + 2f),
                    if ((r + leftCol) % 2 == 0) coordStyleLight else coordStyleDark)

                val c = if (flipped) 7 - i else i
                val bottomRow = if (flipped) 0 else 7
                val bl = topLeft(bottomRow, c)
                val fileLabel = "abcdefgh"[c].toString()
                val m = textMeasurer.measure(fileLabel, coordStyleLight)
                drawText(textMeasurer, fileLabel,
                    Offset(bl.x + sq - m.size.width - 3f, bl.y + sq - m.size.height - 1f),
                    if ((bottomRow + c) % 2 == 0) coordStyleLight else coordStyleDark)
            }
        }

        for (r in 0..7) for (c in 0..7) {
            val p = board.getOrNull(r)?.getOrNull(c) ?: EMPTY
            if (p == EMPTY) continue
            val img = images[p] ?: continue
            val tl = topLeft(r, c)
            val pad = sq * 0.04f
            drawImage(
                image = img,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(img.width, img.height),
                dstOffset = IntOffset((tl.x + pad).toInt(), (tl.y + pad).toInt()),
                dstSize = IntSize((sq - 2 * pad).toInt(), (sq - 2 * pad).toInt()),
            )
        }

        for (h in hints) {
            val tl = topLeft(h.r, h.c)
            val center = Offset(tl.x + sq / 2, tl.y + sq / 2)
            val target = board.getOrNull(h.r)?.getOrNull(h.c) ?: EMPTY
            if (target == EMPTY) {
                drawCircle(colors.hint, radius = sq * 0.16f, center = center)
            } else {
                drawCircle(colors.hint, radius = sq * 0.46f, center = center, style = Stroke(width = sq * 0.08f))
            }
        }
    }
}
