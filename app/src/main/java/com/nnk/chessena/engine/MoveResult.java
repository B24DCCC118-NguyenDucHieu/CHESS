package com.nnk.chessena.engine;

/** Kết quả của ChessEngine.movePiece(). */
public final class MoveResult {
    public static final MoveResult INVALID = new MoveResult(false, null, null, null, null, null);

    public final boolean valid;
    public final String captured;
    public final String notation;
    public final CastleSide castle;
    /** != null khi tốt đi tới hàng cuối và đang chờ người chơi chọn quân phong cấp */
    public final Square promotionPos;
    public final GameOver gameOver;

    public MoveResult(boolean valid, String captured, String notation, CastleSide castle,
                      Square promotionPos, GameOver gameOver) {
        this.valid = valid;
        this.captured = captured;
        this.notation = notation;
        this.castle = castle;
        this.promotionPos = promotionPos;
        this.gameOver = gameOver;
    }
}
