package com.nnk.chessena.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * AI: negamax + alpha-beta, đánh giá = giá trị quân + bảng vị trí (PST) + độ cơ động.
 */
public final class ChessAI {

    private ChessAI() {
    }

    private static final int INF = 999_999;
    private static final int MATE_SCORE = 100_000;
    /** Nhiễu ngẫu nhiên cộng vào điểm ở gốc (±4) để AI không đi lặp lại y hệt */
    private static final int NOISE_RANGE = 8;
    /**
     * Thời gian suy nghĩ tối đa cho lượt tìm ở độ sâu đầy đủ (mức Chuyên gia / Kiện tướng).
     * Máy yếu không kịp thì dùng kết quả của độ sâu thấp hơn một bậc đã tìm xong trước đó.
     */
    public static final long DEFAULT_TIME_LIMIT_MS = 3000;

    /** Ném ra khi hết giờ để thoát nhanh khỏi đệ quy */
    private static final class TimeUp extends RuntimeException {
        TimeUp() {
            super(null, null, false, false); // không cần stack trace
        }
    }

    private static int pieceValue(char piece) {
        switch (piece) {
            case 'p': return 100;
            case 'n': return 320;
            case 'b': return 330;
            case 'r': return 500;
            case 'q': return 900;
            case 'k': return 20000;
            default: return 0;
        }
    }

    private static final int[][] PST_PAWN = {
            {0, 0, 0, 0, 0, 0, 0, 0},
            {10, 10, 10, 10, 10, 10, 10, 10},
            {5, 5, 10, 15, 15, 10, 5, 5},
            {0, 0, 0, 20, 20, 0, 0, 0},
            {5, -5, -10, 25, 25, -10, -5, 5},
            {5, 10, 10, 20, 20, 10, 10, 5},
            {50, 50, 50, 50, 50, 50, 50, 50},
            {0, 0, 0, 0, 0, 0, 0, 0},
    };
    private static final int[][] PST_KNIGHT = {
            {-50, -40, -30, -30, -30, -30, -40, -50},
            {-40, -20, 0, 5, 5, 0, -20, -40},
            {-30, 5, 10, 15, 15, 10, 5, -30},
            {-30, 0, 15, 20, 20, 15, 0, -30},
            {-30, 5, 15, 20, 20, 15, 5, -30},
            {-30, 0, 10, 15, 15, 10, 0, -30},
            {-40, -20, 0, 0, 0, 0, -20, -40},
            {-50, -40, -30, -30, -30, -30, -40, -50},
    };
    private static final int[][] PST_BISHOP = PST_KNIGHT;
    private static final int[][] PST_ROOK = {
            {0, 0, 0, 5, 5, 0, 0, 0},
            {0, 0, 0, 10, 10, 0, 0, 0},
            {0, 0, 0, 10, 10, 0, 0, 0},
            {0, 0, 0, 10, 10, 0, 0, 0},
            {0, 0, 0, 10, 10, 0, 0, 0},
            {0, 0, 0, 10, 10, 0, 0, 0},
            {25, 25, 25, 25, 25, 25, 25, 25},
            {0, 0, 0, 0, 0, 0, 0, 0},
    };
    private static final int[][] PST_QUEEN = PST_ROOK;
    private static final int[][] PST_KING = {
            {-30, -40, -40, -50, -50, -40, -40, -30},
            {-30, -40, -40, -50, -50, -40, -40, -30},
            {-30, -40, -40, -50, -50, -40, -40, -30},
            {-30, -40, -40, -50, -50, -40, -40, -30},
            {-20, -30, -30, -40, -40, -30, -30, -20},
            {-10, -20, -20, -20, -20, -20, -20, -10},
            {20, 20, 0, 0, 0, 0, 20, 20},
            {20, 30, 10, 0, 0, 10, 30, 20},
    };

    private static int pstValue(char pieceChar, int row, int col, char color) {
        int r = color == 'b' ? row : 7 - row;
        switch (pieceChar) {
            case 'p': return PST_PAWN[r][col];
            case 'n': return PST_KNIGHT[r][col];
            case 'b': return PST_BISHOP[r][col];
            case 'r': return PST_ROOK[r][col];
            case 'q': return PST_QUEEN[r][col];
            case 'k': return PST_KING[r][col];
            default: return 0;
        }
    }

    /** Port evaluateBoard(): điểm dương có lợi cho Trắng. */
    public static int evaluateBoard(ChessEngine engine) {
        String[][] board = engine.getBoard();
        int score = 0;
        int mobilityWhite = 0;
        int mobilityBlack = 0;
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                String p = board[r][c];
                char color = p.charAt(0);
                if (color == '_') continue; // ô trống
                char piece = p.charAt(1);
                int v = pieceValue(piece) + pstValue(piece, r, c, color);
                if (color == 'w') score += v; else score -= v;
                int n = engine.pseudoMobility(p, r, c);
                if (color == 'w') mobilityWhite += n; else mobilityBlack += n;
            }
        }
        score += 5 * (mobilityWhite - mobilityBlack);
        return score;
    }

    private static final class Candidate {
        final Square from;
        final Square to;
        /** Điểm sắp xếp: ăn quân giá trị cao bằng quân giá trị thấp được thử trước (MVV-LVA) */
        final int order;

        Candidate(Square from, Square to, int order) {
            this.from = from;
            this.to = to;
            this.order = order;
        }
    }

    /**
     * Mọi nước đi hợp lệ của bên đang tới lượt. Nước ăn quân xếp trước, ăn quân càng giá trị bằng
     * quân càng rẻ càng lên đầu (MVV-LVA), phong cấp cũng được ưu tiên – để alpha-beta cắt tỉa sớm.
     */
    private static List<Candidate> generate(ChessEngine engine) {
        String[][] board = engine.getBoard();
        List<Move> legal = engine.allMovesFor(engine.getTurn());
        List<Candidate> moves = new ArrayList<>(legal.size());
        for (Move m : legal) {
            char mover = board[m.from.r][m.from.c].charAt(1);
            String target = board[m.to.r][m.to.c];
            int order = 0;
            if (!target.equals(ChessEngine.EMPTY)) {
                order = 10 * pieceValue(target.charAt(1)) - pieceValue(mover) + 100_000;
            } else if (mover == 'p' && m.from.c != m.to.c) {
                order = 10 * pieceValue('p') - pieceValue('p') + 100_000; // bắt Tốt qua đường
            }
            if (mover == 'p' && (m.to.r == 0 || m.to.r == 7)) order += 9 * pieceValue('q'); // phong cấp
            moves.add(new Candidate(m.from, m.to, order));
        }
        moves.sort((a, b) -> Integer.compare(b.order, a.order)); // sort ổn định
        return moves;
    }

    /** Điểm khi bên đang tới lượt không còn nước đi: bị chiếu hết = thua (càng sớm càng tệ), pat = hoà. */
    private static int noMovesScore(ChessEngine engine, int depth) {
        return engine.isKingUnderAttack(engine.getTurn()) ? -(MATE_SCORE + depth) : 0;
    }

    /**
     * Port negamax(): trả về điểm theo góc nhìn bên đang tới lượt.
     * @param deadline mốc System.nanoTime() phải dừng, 0 = không giới hạn
     */
    private static int negamax(ChessEngine engine, int depth, int alphaIn, int beta, long deadline) {
        if (deadline != 0 && System.nanoTime() > deadline) throw new TimeUp();
        int sign = engine.getTurn() == 'w' ? 1 : -1;
        if (depth == 0) {
            // ở lá vẫn nhận ra chiếu hết / pat để AI mức thấp cũng không bỏ lỡ chiếu hết 1 nước
            if (!engine.hasLegalMoveFast()) return noMovesScore(engine, 0);
            return evaluateBoard(engine) * sign;
        }

        int[] moves = engine.moveBuffer(depth);
        int n = engine.genLegal(moves, false);
        if (n == 0) return noMovesScore(engine, depth);
        String[][] board = engine.getBoard();
        scoreMoves(board, moves, n, engine.killer(depth, 0), engine.killer(depth, 1));

        int alpha = alphaIn;
        int value = Integer.MIN_VALUE + 1;
        for (int i = 0; i < n; i++) {
            // chọn nước có điểm sắp xếp cao nhất trong phần còn lại (nếu cắt tỉa sớm thì khỏi phải sắp xếp hết)
            int bi = i;
            for (int j = i + 1; j < n; j++) if (moves[j] > moves[bi]) bi = j;
            int packed = moves[bi];
            moves[bi] = moves[i];
            int code = packed & 0xFFF;
            engine.makeMove(code >> 9, (code >> 6) & 7, (code >> 3) & 7, code & 7);
            int score = -negamax(engine, depth - 1, -beta, -alpha, deadline);
            engine.unmakeMove();
            if (score > value) value = score;
            if (score > alpha) alpha = score;
            if (alpha >= beta) {
                if (board[code >> 3 & 7][code & 7].equals(ChessEngine.EMPTY) && !isEnPassant(board, code)) {
                    engine.storeKiller(depth, code); // nước yên lặng gây cắt tỉa: thử sớm ở các nhánh anh em
                }
                break;
            }
        }
        return value;
    }

    /** Nước [code] (đọc trên bàn cờ trước khi đi) có phải bắt Tốt qua đường không. */
    private static boolean isEnPassant(String[][] board, int code) {
        return board[code >> 9][(code >> 6) & 7].charAt(1) == 'p' && ((code >> 6) & 7) != (code & 7);
    }

    /** Gắn điểm sắp xếp (MVV-LVA, phong cấp) vào các bit cao của mỗi nước: số lớn hơn = thử trước. */
    private static void scoreMoves(String[][] board, int[] moves, int n, int killer0, int killer1) {
        for (int i = 0; i < n; i++) {
            int code = moves[i];
            int fr = code >> 9;
            int fc = (code >> 6) & 7;
            int tr = (code >> 3) & 7;
            int tc = code & 7;
            char mover = board[fr][fc].charAt(1);
            String target = board[tr][tc];
            int order = 0;
            if (!target.equals(ChessEngine.EMPTY)) {
                order = 10 * pieceValue(target.charAt(1)) - pieceValue(mover) + 100_000;
            } else if (mover == 'p' && fc != tc) {
                order = 10 * pieceValue('p') - pieceValue('p') + 100_000; // bắt Tốt qua đường
            }
            if (mover == 'p' && (tr == 0 || tr == 7)) order += 9 * pieceValue('q'); // phong cấp
            if (order == 0 && (code == killer0 || code == killer1)) order = 90_000; // killer: sau nước ăn quân
            if (order < 0) order = 0; // phòng số âm khi Vua ăn quân
            moves[i] = (order << 12) | code;
        }
    }

    public static Move findBestMove(ChessEngine source, Difficulty difficulty) {
        return findBestMove(source, difficulty, new Random());
    }

    public static Move findBestMove(ChessEngine source, Difficulty difficulty, Random random) {
        return findBestMove(source, difficulty, random, DEFAULT_TIME_LIMIT_MS);
    }

    /**
     * Port makeAIMove(): thử mọi nước hợp lệ của bên đang tới lượt, chọn nước có điểm cao nhất
     * (cộng thêm nhiễu ngẫu nhiên ±4 để AI không đi lặp lại).
     * Mức sâu (≥ 4): tìm trước ở độ sâu thấp hơn một bậc, rồi tìm ở độ sâu đầy đủ trong
     * [timeLimitMs]; hết giờ thì dùng kết quả bậc thấp hơn. Nước tốt nhất của bậc trước được
     * thử đầu tiên nên alpha-beta cắt tỉa nhiều hơn, bù lại phần tìm thêm.
     * Chạy trên bản sao của engine nên an toàn khi gọi từ luồng nền.
     */
    public static Move findBestMove(ChessEngine source, Difficulty difficulty, Random random, long timeLimitMs) {
        ChessEngine engine = source.copyForSearch();
        List<Candidate> all = generate(engine);
        if (all.isEmpty()) return null;
        if (difficulty.depth < 4) return searchRoot(engine, all, difficulty.depth, random, 0);

        Move shallow = searchRoot(engine, all, difficulty.depth - 1, random, 0);
        // đưa nước tốt nhất vừa tìm được lên đầu danh sách
        for (int i = 0; i < all.size(); i++) {
            Candidate c = all.get(i);
            if (c.from.equals(shallow.from) && c.to.equals(shallow.to)) {
                all.add(0, all.remove(i));
                break;
            }
        }
        long deadline = System.nanoTime() + timeLimitMs * 1_000_000L;
        try {
            return searchRoot(engine, all, difficulty.depth, random, deadline);
        } catch (TimeUp e) {
            return shallow; // engine là bản sao nên bỏ luôn, không cần dọn trạng thái dở dang
        }
    }

    private static Move searchRoot(ChessEngine engine, List<Candidate> all, int depth, Random random, long deadline) {
        double bestScore = Double.NEGATIVE_INFINITY;
        int bestRaw = -INF; // điểm thật cao nhất đã thấy (chưa cộng nhiễu)
        Candidate best = all.get(random.nextInt(all.size()));
        for (Candidate cand : all) {
            engine.pushSnapshot();
            engine.applyMoveSilent(cand.from.r, cand.from.c, cand.to.r, cand.to.c);
            // Nhiễu tối đa ±4 nên nước kém nước tốt nhất hơn 8 điểm không thể được chọn:
            // chỉ cần biết "nó tệ hơn ngưỡng" chứ không cần điểm chính xác → cắt tỉa ngay ở gốc.
            int alpha = bestRaw == -INF ? -INF : bestRaw - NOISE_RANGE;
            int score = -negamax(engine, depth - 1, -INF, -alpha, deadline);
            engine.popSnapshot();
            if (score <= alpha) continue;
            bestRaw = Math.max(bestRaw, score);
            // nhiễu chỉ áp dụng cho thế cờ thường; điểm chiếu hết giữ nguyên để luôn chọn nước chiếu hết nhanh nhất
            boolean mateScore = Math.abs(score) >= MATE_SCORE / 2;
            double adjusted = mateScore ? score : score + (random.nextDouble() * NOISE_RANGE - NOISE_RANGE / 2.0);
            if (adjusted > bestScore) {
                bestScore = adjusted;
                best = cand;
            }
        }
        return new Move(best.from, best.to);
    }

    // ------------------------------------------------------------------
    //  Phân tích ván (dùng cho màn Xem lại)
    // ------------------------------------------------------------------

    /** Điểm của nước đã đi so với nước tốt nhất, theo góc nhìn bên đi nước đó. */
    public static final class MoveScore {
        public final Move best;
        public final int bestScore;
        public final int playedScore;

        MoveScore(Move best, int bestScore, int playedScore) {
            this.best = best;
            this.bestScore = bestScore;
            this.playedScore = playedScore;
        }
    }

    /** Ngưỡng coi là điểm chiếu hết (để phần phân tích nhận ra "bỏ lỡ / để bị chiếu hết") */
    public static boolean isMateScore(int score) {
        return Math.abs(score) >= MATE_SCORE / 2;
    }

    /**
     * Chấm nước [played] trong thế cờ [source] ở độ sâu [depth] (không nhiễu ngẫu nhiên).
     * Chấm nước đã đi trước rồi dùng điểm đó làm ngưỡng alpha-beta cho các nước còn lại,
     * nên chỉ những nước tốt hơn mới phải tính chính xác.
     */
    public static MoveScore scoreMove(ChessEngine source, Move played, char promotion, int depth) {
        ChessEngine e = source.copyForSearch();
        char promo = promotion != 0 ? promotion : 'q';
        e.pushSnapshot();
        e.applyMoveSilent(played.from.r, played.from.c, played.to.r, played.to.c, promo);
        int playedScore = -negamax(e, depth - 1, -INF, INF, 0);
        e.popSnapshot();

        int best = playedScore;
        Move bestMove = played;
        for (Candidate c : generate(e)) {
            if (c.from.equals(played.from) && c.to.equals(played.to)) continue;
            e.pushSnapshot();
            e.applyMoveSilent(c.from.r, c.from.c, c.to.r, c.to.c);
            int score = -negamax(e, depth - 1, -INF, -best, 0);
            e.popSnapshot();
            if (score > best) {
                best = score;
                bestMove = new Move(c.from, c.to);
            }
        }
        return new MoveScore(bestMove, best, playedScore);
    }
}
