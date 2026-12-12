package com.nnk.chessena.engine;

import java.util.ArrayList;
import java.util.List;

/**
 * Port từ dự án web kì trước:
 *  - chesswebsite/src/components/chess.tsx  (getMoves, canCastle, movePiece, promote, toChessNotation)
 *  - chess-online-server/ChessEngine.js     (cấu trúc class, movePiece trả về kết quả)
 *
 * Giữ nguyên cách biểu diễn bàn cờ của bản web:
 *   board[row][col] là String 2 ký tự: màu ('w'/'b') + loại quân ('p','r','n','b','q','k'),
 *   ô trống là "__". Hàng 0 là phía quân Đen, hàng 7 là phía quân Trắng.
 *
 * Giữ nguyên luật như bản web: ván kết thúc khi một bên ĂN ĐƯỢC VUA của đối phương.
 */
public class ChessEngine {

    public static final String EMPTY = "__";

    public static final String[][] INITIAL_BOARD = {
            {"br", "bn", "bb", "bq", "bk", "bb", "bn", "br"},
            {"bp", "bp", "bp", "bp", "bp", "bp", "bp", "bp"},
            {EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY},
            {EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY},
            {EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY},
            {EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY},
            {"wp", "wp", "wp", "wp", "wp", "wp", "wp", "wp"},
            {"wr", "wn", "wb", "wq", "wk", "wb", "wn", "wr"},
    };

    public static final int[][] ROOK_DIRS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    public static final int[][] BISHOP_DIRS = {{1, 1}, {-1, -1}, {1, -1}, {-1, 1}};
    public static final int[][] QUEEN_DIRS = {
            {1, 0}, {-1, 0}, {0, 1}, {0, -1},
            {1, 1}, {-1, -1}, {1, -1}, {-1, 1},
    };
    public static final int[][] KNIGHT_JUMPS = {
            {2, 1}, {2, -1}, {-2, 1}, {-2, -1},
            {1, 2}, {1, -2}, {-1, 2}, {-1, -2},
    };
    private static final String FILES = "abcdefgh";
    private static final String RANKS = "87654321";

    public static String[][] initialBoard() {
        return deepCopy(INITIAL_BOARD);
    }

    public static String[][] deepCopy(String[][] board) {
        String[][] copy = new String[board.length][];
        for (int r = 0; r < board.length; r++) copy[r] = board[r].clone();
        return copy;
    }

    private String[][] board = initialBoard();
    private char turn = 'w';
    private MovedFlags moved = new MovedFlags();
    private final List<MoveRecord> moveHistory = new ArrayList<>();
    /** Quân Trắng đã bị ăn (giống whiteLost trong bản web) */
    private final List<String> whiteLost = new ArrayList<>();
    /** Quân Đen đã bị ăn */
    private final List<String> blackLost = new ArrayList<>();

    private Square pendingPromotion = null;
    private GameOver gameOver = null;

    public String[][] getBoard() { return board; }
    public char getTurn() { return turn; }
    public MovedFlags getMoved() { return moved; }
    public List<MoveRecord> getMoveHistory() { return moveHistory; }
    public List<String> getWhiteLost() { return whiteLost; }
    public List<String> getBlackLost() { return blackLost; }
    public Square getPendingPromotion() { return pendingPromotion; }
    public GameOver getGameOver() { return gameOver; }

    public void reset() {
        board = initialBoard();
        turn = 'w';
        moved = new MovedFlags();
        moveHistory.clear();
        whiteLost.clear();
        blackLost.clear();
        pendingPromotion = null;
        gameOver = null;
    }

    /** Dùng cho Puzzle: nạp một thế cờ bất kì (mặc định coi như Vua/Xe đã di chuyển – không nhập thành). */
    public void loadPosition(String[][] rows, char sideToMove) {
        loadPosition(rows, sideToMove, new MovedFlags(true, true, true, true, true, true));
    }

    public void loadPosition(String[][] rows, char sideToMove, MovedFlags movedFlags) {
        reset();
        board = deepCopy(rows);
        turn = sideToMove;
        moved = movedFlags;
    }

    public boolean inBounds(int r, int c) {
        return r >= 0 && r <= 7 && c >= 0 && c <= 7;
    }

    private boolean isEmptySquare(int r, int c) {
        return inBounds(r, c) && board[r][c].equals(EMPTY);
    }

    private boolean isEnemy(int r, int c, char color) {
        return inBounds(r, c) && !board[r][c].equals(EMPTY) && board[r][c].charAt(0) != color;
    }

    private void addRay(List<Square> moves, int r, int c, int dr, int dc, boolean repeat, char color) {
        int row = r + dr;
        int col = c + dc;
        while (inBounds(row, col)) {
            if (isEmptySquare(row, col)) {
                moves.add(new Square(row, col));
            } else {
                if (isEnemy(row, col, color)) moves.add(new Square(row, col));
                break;
            }
            if (!repeat) break;
            row += dr;
            col += dc;
        }
    }

    // ------------------------------------------------------------------
    //  getMoves – port 1:1 từ chess.tsx / ChessEngine.js
    // ------------------------------------------------------------------
    public List<Square> getMoves(String piece, int r, int c) {
        List<Square> moves = new ArrayList<>(28);
        if (piece == null || piece.length() < 2 || piece.equals(EMPTY) || !inBounds(r, c)) return moves;

        char type = piece.charAt(1);
        char color = piece.charAt(0);

        switch (type) {
            case 'p': {
                int dir = color == 'w' ? -1 : 1;
                int startRow = color == 'w' ? 6 : 1;
                int one = r + dir;
                if (inBounds(one, c) && isEmptySquare(one, c)) {
                    moves.add(new Square(one, c));
                    int two = r + 2 * dir;
                    if (r == startRow && inBounds(two, c) && isEmptySquare(two, c)) moves.add(new Square(two, c));
                }
                for (int dc : new int[]{-1, 1}) {
                    int nr = r + dir;
                    int nc = c + dc;
                    if (inBounds(nr, nc) && isEnemy(nr, nc, color)) moves.add(new Square(nr, nc));
                }
                break;
            }
            case 'r':
                for (int[] d : ROOK_DIRS) addRay(moves, r, c, d[0], d[1], true, color);
                break;
            case 'b':
                for (int[] d : BISHOP_DIRS) addRay(moves, r, c, d[0], d[1], true, color);
                break;
            case 'q':
                for (int[] d : QUEEN_DIRS) addRay(moves, r, c, d[0], d[1], true, color);
                break;
            case 'k':
                for (int[] d : QUEEN_DIRS) addRay(moves, r, c, d[0], d[1], false, color);
                if (canCastle(r, CastleSide.KINGSIDE)) moves.add(new Square(r, 6));
                if (canCastle(r, CastleSide.QUEENSIDE)) moves.add(new Square(r, 2));
                break;
            case 'n':
                for (int[] j : KNIGHT_JUMPS) {
                    int nr = r + j[0];
                    int nc = c + j[1];
                    if (inBounds(nr, nc) && (isEmptySquare(nr, nc) || isEnemy(nr, nc, color))) {
                        moves.add(new Square(nr, nc));
                    }
                }
                break;
            default:
                break;
        }
        return moves;
    }

    /** Port từ canCastle() – điều kiện nhập thành giống hệt bản web. */
    public boolean canCastle(int row, CastleSide side) {
        String[][] b = board;
        MovedFlags m = moved;
        if (turn == 'w' && row == 7) {
            if (side == CastleSide.KINGSIDE) {
                return !m.wk && !m.wr2 && b[7][5].equals(EMPTY) && b[7][6].equals(EMPTY)
                        && b[7][4].equals("wk") && b[7][7].equals("wr");
            } else {
                return !m.wk && !m.wr1 && b[7][1].equals(EMPTY) && b[7][2].equals(EMPTY) && b[7][3].equals(EMPTY)
                        && b[7][4].equals("wk") && b[7][0].equals("wr");
            }
        }
        if (turn == 'b' && row == 0) {
            if (side == CastleSide.KINGSIDE) {
                return !m.bk && !m.br2 && b[0][5].equals(EMPTY) && b[0][6].equals(EMPTY)
                        && b[0][4].equals("bk") && b[0][7].equals("br");
            } else {
                return !m.bk && !m.br1 && b[0][1].equals(EMPTY) && b[0][2].equals(EMPTY) && b[0][3].equals(EMPTY)
                        && b[0][4].equals("bk") && b[0][0].equals("br");
            }
        }
        return false;
    }

    /** Nước đi hợp lệ của quân tại (r,c) – chỉ khi đến lượt màu đó. */
    public List<Square> legalMovesFrom(int r, int c) {
        if (!inBounds(r, c) || gameOver != null || pendingPromotion != null) return new ArrayList<>();
        String piece = board[r][c];
        if (piece.equals(EMPTY) || piece.charAt(0) != turn) return new ArrayList<>();
        return getMoves(piece, r, c);
    }

    public List<Move> allMovesFor(char color) {
        List<Move> res = new ArrayList<>(40);
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                String p = board[r][c];
                if (!p.equals(EMPTY) && p.charAt(0) == color) {
                    for (Square m : getMoves(p, r, c)) res.add(new Move(new Square(r, c), m));
                }
            }
        }
        return res;
    }

    /**
     * Bổ sung cho giao diện (không đổi luật): vua màu [color] có đang bị quân đối phương nhắm tới không.
     * Dùng để tô đỏ ô vua và hiện chữ "Chiếu!" – vì theo luật bản web, để vua bị ăn là thua.
     */
    public boolean isKingUnderAttack(char color) {
        Square king = kingSquare(color);
        if (king == null) return false;
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                String p = board[r][c];
                if (!p.equals(EMPTY) && p.charAt(0) != color && getMoves(p, r, c).contains(king)) return true;
            }
        }
        return false;
    }

    public Square kingSquare(char color) {
        String king = color + "k";
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                if (board[r][c].equals(king)) return new Square(r, c);
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    //  movePiece – port từ chess.tsx (bản offline có chọn quân phong cấp)
    // ------------------------------------------------------------------
    public MoveResult movePiece(int fromRow, int fromCol, int toRow, int toCol) {
        if (gameOver != null || pendingPromotion != null) return MoveResult.INVALID;
        if (!inBounds(fromRow, fromCol) || !inBounds(toRow, toCol)) return MoveResult.INVALID;

        String[][] b = board;
        String piece = b[fromRow][fromCol];
        if (piece.equals(EMPTY) || piece.charAt(0) != turn) return MoveResult.INVALID;

        boolean isValid = getMoves(piece, fromRow, fromCol).contains(new Square(toRow, toCol));
        if (!isValid) return MoveResult.INVALID;

        String captured = b[toRow][toCol];
        String notation = toChessNotation(fromRow, fromCol, toRow, toCol, piece, captured);
        moveHistory.add(new MoveRecord(notation, piece.charAt(0)));

        if (!captured.equals(EMPTY)) {
            if (captured.charAt(0) == 'w') whiteLost.add(captured);
            else blackLost.add(captured);
        }

        CastleSide castle = applyCastleAndFlags(piece, fromCol, toRow, toCol);

        b[fromRow][fromCol] = EMPTY;
        b[toRow][toCol] = piece;

        // Luật của bản web: ăn được vua là thắng
        if (captured.equals("wk") || captured.equals("bk")) {
            char winner = captured.equals("wk") ? 'b' : 'w';
            GameOver over = new GameOver(winner, winner == 'w' ? "Trắng thắng!" : "Đen thắng!");
            gameOver = over;
            return new MoveResult(true, captured, notation, castle, null, over);
        }

        // checkPromotion – chờ người chơi chọn quân (promote())
        Square promoPos = null;
        if ((piece.equals("wp") && toRow == 0) || (piece.equals("bp") && toRow == 7)) {
            promoPos = new Square(toRow, toCol);
            pendingPromotion = promoPos;
        }

        turn = turn == 'w' ? 'b' : 'w';
        return new MoveResult(true, captured, notation, castle, promoPos, null);
    }

    /** Port từ promote(newPiece): newPiece là 'q','r','b','n'. */
    public boolean promote(char newPiece) {
        Square pos = pendingPromotion;
        if (pos == null) return false;
        if ("qrbn".indexOf(newPiece) < 0) return false;
        char color = board[pos.r][pos.c].charAt(0);
        board[pos.r][pos.c] = "" + color + newPiece;
        pendingPromotion = null;
        if (!moveHistory.isEmpty()) {
            MoveRecord last = moveHistory.remove(moveHistory.size() - 1);
            moveHistory.add(new MoveRecord(last.notation + "=" + Character.toUpperCase(newPiece), last.color));
        }
        return true;
    }

    /** Hết giờ / đầu hàng – kết thúc ván từ bên ngoài. */
    public void endGame(char winner, String message) {
        gameOver = new GameOver(winner, message);
    }

    // ------------------------------------------------------------------
    //  Dùng cho AI: applyMoveSilent + snapshot (port từ chess.tsx)
    // ------------------------------------------------------------------
    private static final class Snapshot {
        final String[][] board;
        final MovedFlags moved;
        final char turn;

        Snapshot(String[][] board, MovedFlags moved, char turn) {
            this.board = board;
            this.moved = moved;
            this.turn = turn;
        }
    }

    private final ArrayList<Snapshot> snapshotStack = new ArrayList<>();

    void pushSnapshot() {
        snapshotStack.add(new Snapshot(deepCopy(board), moved.copy(), turn));
    }

    void popSnapshot() {
        if (snapshotStack.isEmpty()) return;
        Snapshot s = snapshotStack.remove(snapshotStack.size() - 1);
        board = s.board;
        moved = s.moved;
        turn = s.turn;
    }

    /** Đi quân "im lặng" (không lịch sử, không âm thanh), tự động phong Hậu. */
    void applyMoveSilent(int fromRow, int fromCol, int toRow, int toCol) {
        String[][] b = board;
        String piece = b[fromRow][fromCol];
        applyCastleAndFlags(piece, fromCol, toRow, toCol);
        b[fromRow][fromCol] = EMPTY;
        boolean promote = (piece.equals("wp") && toRow == 0) || (piece.equals("bp") && toRow == 7);
        b[toRow][toCol] = promote ? piece.charAt(0) + "q" : piece;
        turn = turn == 'w' ? 'b' : 'w';
    }

    /** Bản sao độc lập để AI tính toán trên luồng nền mà không đụng vào ván đang hiển thị. */
    public ChessEngine copyForSearch() {
        ChessEngine e = new ChessEngine();
        e.board = deepCopy(board);
        e.turn = turn;
        e.moved = moved.copy();
        return e;
    }

    private CastleSide applyCastleAndFlags(String piece, int fromCol, int toRow, int toCol) {
        String[][] b = board;
        CastleSide castle = null;
        if (piece.equals("wk")) {
            if (!moved.wk && toRow == 7 && toCol == 6) {
                b[7][5] = b[7][7];
                b[7][7] = EMPTY;
                moved.wr2 = true;
                castle = CastleSide.KINGSIDE;
            } else if (!moved.wk && toRow == 7 && toCol == 2) {
                b[7][3] = b[7][0];
                b[7][0] = EMPTY;
                moved.wr1 = true;
                castle = CastleSide.QUEENSIDE;
            }
            moved.wk = true;
        } else if (piece.equals("bk")) {
            if (!moved.bk && toRow == 0 && toCol == 6) {
                b[0][5] = b[0][7];
                b[0][7] = EMPTY;
                moved.br2 = true;
                castle = CastleSide.KINGSIDE;
            } else if (!moved.bk && toRow == 0 && toCol == 2) {
                b[0][3] = b[0][0];
                b[0][0] = EMPTY;
                moved.br1 = true;
                castle = CastleSide.QUEENSIDE;
            }
            moved.bk = true;
        }
        if (piece.equals("wr") && fromCol == 0) moved.wr1 = true;
        if (piece.equals("wr") && fromCol == 7) moved.wr2 = true;
        if (piece.equals("br") && fromCol == 0) moved.br1 = true;
        if (piece.equals("br") && fromCol == 7) moved.br2 = true;
        return castle;
    }

    /** Port từ toChessNotation(): "e4", "Nf3", bổ sung 'x' khi ăn quân, O-O khi nhập thành. */
    public static String toChessNotation(int fromRow, int fromCol, int toRow, int toCol, String piece, String captured) {
        if (piece.charAt(1) == 'k' && Math.abs(toCol - fromCol) == 2) return toCol == 6 ? "O-O" : "O-O-O";
        String to = squareName(toRow, toCol);
        boolean isPawn = piece.charAt(1) == 'p';
        String pieceChar = isPawn ? "" : String.valueOf(Character.toUpperCase(piece.charAt(1)));
        String capture = "";
        if (!captured.equals(EMPTY)) capture = isPawn ? FILES.charAt(fromCol) + "x" : "x";
        return pieceChar + capture + to;
    }

    public static String squareName(int r, int c) {
        return "" + FILES.charAt(c) + RANKS.charAt(r);
    }
}
