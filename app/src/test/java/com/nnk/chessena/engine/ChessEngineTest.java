package com.nnk.chessena.engine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.nnk.chessena.ui.screens.puzzle.Puzzle;
import com.nnk.chessena.ui.screens.puzzle.Puzzles;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertNull;

/** Chạy: chuột phải thư mục test → Run 'Tests in engine' (không cần emulator). */
public class ChessEngineTest {

    /** Tạo bàn cờ trống rồi đặt quân theo cặp ("e8", "bk"), ("e1", "wq")... */
    private static String[][] emptyRows(String... squareAndPiece) {
        String[][] rows = new String[8][8];
        for (String[] row : rows) java.util.Arrays.fill(row, ChessEngine.EMPTY);
        for (int i = 0; i < squareAndPiece.length; i += 2) {
            String sq = squareAndPiece[i];
            rows[8 - (sq.charAt(1) - '0')][sq.charAt(0) - 'a'] = squareAndPiece[i + 1];
        }
        return rows;
    }

    private static MoveRecord last(List<MoveRecord> list) {
        return list.get(list.size() - 1);
    }

    @Test
    public void openingHas20Moves() {
        assertEquals(20, new ChessEngine().allMovesFor('w').size());
    }

    @Test
    public void cannotMoveTwiceInARow() {
        ChessEngine e = new ChessEngine();
        assertTrue(e.movePiece(6, 4, 4, 4).valid);
        assertFalse(e.movePiece(6, 3, 4, 3).valid);
        assertEquals("e4", last(e.getMoveHistory()).notation);
    }

    @Test
    public void kingsideCastling() {
        ChessEngine e = new ChessEngine();
        int[][] moves = {{6, 4, 4, 4}, {1, 4, 3, 4}, {7, 6, 5, 5}, {0, 1, 2, 2}, {7, 5, 4, 2}, {0, 6, 2, 5}};
        for (int[] m : moves) assertTrue(e.movePiece(m[0], m[1], m[2], m[3]).valid);
        MoveResult r = e.movePiece(7, 4, 7, 6);
        assertEquals(CastleSide.KINGSIDE, r.castle);
        assertEquals("wr", e.getBoard()[7][5]);
        assertEquals("O-O", last(e.getMoveHistory()).notation);
    }

    @Test
    public void promotionWaitsForChoice() {
        ChessEngine e = new ChessEngine();
        e.loadPosition(emptyRows("a7", "wp", "h1", "wk", "h8", "bk"), 'w');
        MoveResult r = e.movePiece(1, 0, 0, 0);
        assertEquals(new Square(0, 0), r.promotionPos);
        assertFalse(e.movePiece(0, 7, 0, 6).valid);
        assertTrue(e.promote('n'));
        assertEquals("wn", e.getBoard()[0][0]);
    }

    @Test
    public void aiReturnsLegalMove() {
        ChessEngine e = new ChessEngine();
        e.movePiece(6, 4, 4, 4);
        Move mv = ChessAI.findBestMove(e, Difficulty.HARD);
        assertNotNull(mv);
        assertTrue(e.legalMovesFrom(mv.from.r, mv.from.c).contains(mv.to));
    }

    @Test
    public void aiCapturesFreeQueen() {
        ChessEngine e = new ChessEngine();
        e.loadPosition(emptyRows("e8", "bk", "d5", "wq", "e6", "bp", "a1", "wk"), 'b');
        Move mv = ChessAI.findBestMove(e, Difficulty.MEDIUM);
        assertNotNull(mv);
        assertEquals(new Square(3, 3), mv.to);
    }

    @Test
    public void allPuzzlesAreSolvable() {
        for (Puzzle p : Puzzles.PUZZLES) {
            ChessEngine e = new ChessEngine();
            e.loadPosition(Puzzles.parseFen(p.fen), p.sideToMove);
            for (String m : p.solution) {
                Move mv = Puzzles.parseUci(m);
                MoveResult r = e.movePiece(mv.from.r, mv.from.c, mv.to.r, mv.to.c);
                assertTrue("Câu đố " + p.id + " sai ở nước " + m, r.valid);
                if (r.promotionPos != null) e.promote('q');
            }
            GameOver over = e.getGameOver();
            if (p.mate) {
                // câu đố chiếu hết: kết thúc phải đúng là chiếu hết, bên giải thắng
                assertNotNull("Câu đố " + p.id + " chưa chiếu hết", over);
                assertFalse("Câu đố " + p.id + " lại thành hoà", over.isDraw());
                assertEquals("Câu đố " + p.id + " sai bên thắng", p.sideToMove, over.winner);
            } else {
                // câu đố ăn quân: ván không được kết thúc (vd hoà vì thiếu quân sau khi ăn)
                assertNull("Câu đố " + p.id + " kết thúc bất ngờ: " + (over != null ? over.message : ""), over);
            }
        }
    }

    @Test
    public void puzzleIdsAreUnique() {
        java.util.Set<Integer> ids = new java.util.HashSet<>();
        for (Puzzle p : Puzzles.PUZZLES) assertTrue("Trùng id câu đố " + p.id, ids.add(p.id));
    }

    // ------------------------------------------------------------------
    //  Luật cờ chuẩn
    // ------------------------------------------------------------------

    private static void play(ChessEngine e, String... uci) {
        for (String m : uci) {
            Move mv = Puzzles.parseUci(m);
            MoveResult r = e.movePiece(mv.from.r, mv.from.c, mv.to.r, mv.to.c);
            assertTrue("Nước " + m + " phải hợp lệ", r.valid);
        }
    }

    private static boolean canMove(ChessEngine e, String from, String to) {
        Move mv = Puzzles.parseUci(from + to);
        return e.legalMovesFrom(mv.from.r, mv.from.c).contains(mv.to);
    }

    @Test
    public void foolsMateIsCheckmate() {
        ChessEngine e = new ChessEngine();
        play(e, "f2f3", "e7e5", "g2g4", "d8h4");
        assertNotNull(e.getGameOver());
        assertEquals('b', e.getGameOver().winner);
        assertEquals("Qh4#", last(e.getMoveHistory()).notation);
        assertFalse(e.movePiece(6, 0, 5, 0).valid);
    }

    @Test
    public void checkIsMarkedAndMustBeAnswered() {
        ChessEngine e = new ChessEngine();
        play(e, "e2e4", "f7f6", "d1h5");
        assertEquals("Qh5+", last(e.getMoveHistory()).notation);
        assertTrue(e.isKingUnderAttack('b'));
        assertNull(e.getGameOver());
        // đang bị chiếu: chỉ còn g7g6 (chặn); Vua không được đi f7 vì Hậu vẫn canh ô đó
        assertFalse(canMove(e, "a7", "a6"));
        assertFalse(canMove(e, "e8", "f7"));
        assertTrue(canMove(e, "g7", "g6"));
    }

    @Test
    public void stalemateIsDraw() {
        ChessEngine e = new ChessEngine();
        e.loadPosition(emptyRows("h8", "bk", "f7", "wk", "g5", "wq"), 'w');
        MoveResult r = e.movePiece(3, 6, 2, 6); // Qg5-g6
        assertTrue(r.valid);
        assertNotNull(r.gameOver);
        assertTrue(r.gameOver.isDraw());
    }

    @Test
    public void pinnedPieceCannotMove() {
        ChessEngine e = new ChessEngine();
        e.loadPosition(emptyRows("e1", "wk", "e2", "wb", "e8", "br", "a8", "bk"), 'w');
        assertTrue(e.legalMovesFrom(6, 4).isEmpty());
    }

    @Test
    public void kingCannotStepIntoCheck() {
        ChessEngine e = new ChessEngine();
        e.loadPosition(emptyRows("e1", "wk", "d8", "br", "h8", "bk"), 'w');
        assertFalse(canMove(e, "e1", "d1"));
        assertFalse(canMove(e, "e1", "d2"));
        assertTrue(canMove(e, "e1", "e2"));
        assertTrue(canMove(e, "e1", "f1"));
    }

    @Test
    public void enPassantOnlyRightAfterDoubleStep() {
        ChessEngine e = new ChessEngine();
        play(e, "e2e4", "a7a6", "e4e5", "d7d5");
        assertTrue(canMove(e, "e5", "d6"));
        play(e, "e5d6");
        assertEquals("wp", e.getBoard()[2][3]);
        assertEquals(ChessEngine.EMPTY, e.getBoard()[3][3]); // Tốt Đen ở d5 đã bị ăn
        assertEquals("exd6", last(e.getMoveHistory()).notation);
        assertEquals(1, e.getBlackLost().size());

        ChessEngine f = new ChessEngine();
        play(f, "e2e4", "a7a6", "e4e5", "d7d5", "h2h3", "a6a5");
        assertFalse(canMove(f, "e5", "d6")); // đã lỡ cơ hội
    }

    @Test
    public void loadPositionWithEnPassantTarget() {
        // online: nạp lại bàn cờ từ server sau khi Đen vừa đi d7-d5
        String[][] rows = emptyRows("e1", "wk", "e8", "bk", "e5", "wp", "d5", "bp");
        ChessEngine e = new ChessEngine();
        e.loadPosition(rows, 'w', new MovedFlags(true, true, true, true, true, true), new Square(2, 3));
        assertTrue(canMove(e, "e5", "d6"));
        ChessEngine f = new ChessEngine();
        f.loadPosition(rows, 'w', new MovedFlags(true, true, true, true, true, true), null);
        assertFalse(canMove(f, "e5", "d6"));
    }

    @Test
    public void enPassantCannotExposeKing() {
        // Tốt Trắng e5 bắt d6 qua đường sẽ mở hàng 5: Xe Đen a5 chiếu Vua Trắng h5
        ChessEngine e = new ChessEngine();
        e.loadPosition(emptyRows("h5", "wk", "e5", "wp", "d7", "bp", "a5", "br", "a8", "bk"), 'b');
        play(e, "d7d5");
        assertFalse(canMove(e, "e5", "d6"));
    }

    @Test
    public void castlingRules() {
        MovedFlags fresh = new MovedFlags();
        // không được nhập thành qua ô bị tấn công (f1)
        ChessEngine a = new ChessEngine();
        a.loadPosition(emptyRows("e1", "wk", "h1", "wr", "f8", "br", "a8", "bk"), 'w', fresh);
        assertFalse(canMove(a, "e1", "g1"));
        // không được nhập thành khi đang bị chiếu
        ChessEngine b = new ChessEngine();
        b.loadPosition(emptyRows("e1", "wk", "h1", "wr", "e8", "br", "a8", "bk"), 'w', fresh.copy());
        assertFalse(canMove(b, "e1", "g1"));
        // ô b1 bị tấn công thì vẫn nhập thành cánh Hậu được (Vua không đi qua b1)
        ChessEngine c = new ChessEngine();
        c.loadPosition(emptyRows("e1", "wk", "a1", "wr", "b8", "br", "h8", "bk"), 'w', fresh.copy());
        assertTrue(canMove(c, "e1", "c1"));
        MoveResult r = c.movePiece(7, 4, 7, 2);
        assertEquals(CastleSide.QUEENSIDE, r.castle);
        assertEquals("wr", c.getBoard()[7][3]);
        // Xe bị ăn tại ô gốc thì mất quyền nhập thành phía đó
        ChessEngine d = new ChessEngine();
        d.loadPosition(emptyRows("e1", "wk", "h1", "wr", "h8", "br", "a8", "bk"), 'b', fresh.copy());
        play(d, "h8h1");
        assertTrue(d.getMoved().wr2);
    }

    @Test
    public void disambiguatesKnightMoves() {
        ChessEngine e = new ChessEngine();
        e.loadPosition(emptyRows("b1", "wn", "f1", "wn", "e8", "bk", "e1", "wk"), 'w');
        play(e, "b1d2");
        assertEquals("Nbd2", last(e.getMoveHistory()).notation);
    }

    @Test
    public void promotionGivesCheckSuffix() {
        ChessEngine e = new ChessEngine();
        e.loadPosition(emptyRows("a7", "wp", "h1", "wk", "h8", "bk"), 'w');
        e.movePiece(1, 0, 0, 0);
        assertTrue(e.promote('q'));
        assertEquals("a8=Q+", last(e.getMoveHistory()).notation);
        assertNull(e.getGameOver());
    }

    @Test
    public void insufficientMaterialIsDraw() {
        ChessEngine e = new ChessEngine();
        e.loadPosition(emptyRows("e1", "wk", "e8", "bk", "c3", "wn", "d5", "bp"), 'w');
        MoveResult r = e.movePiece(5, 2, 3, 3); // Nxd5 -> còn K+N vs K
        assertTrue(r.valid);
        assertNotNull(r.gameOver);
        assertTrue(r.gameOver.isDraw());
    }

    @Test
    public void threefoldRepetitionIsDraw() {
        ChessEngine e = new ChessEngine();
        String[] cycle = {"g1f3", "g8f6", "f3g1", "f6g8"};
        play(e, cycle);
        assertNull(e.getGameOver());
        play(e, cycle);
        assertNotNull(e.getGameOver());
        assertTrue(e.getGameOver().isDraw());
    }

    @Test
    public void aiFindsMateInOne() {
        for (Difficulty d : Difficulty.values()) {
            ChessEngine e = new ChessEngine();
            e.loadPosition(emptyRows("a8", "bk", "c7", "wk", "h1", "wq"), 'w');
            Move mv = ChessAI.findBestMove(e, d);
            MoveResult r = e.movePiece(mv.from.r, mv.from.c, mv.to.r, mv.to.c);
            assertNotNull(d + " phải chiếu hết trong 1 nước", r.gameOver);
            assertEquals('w', r.gameOver.winner);
        }
    }

    @Test
    public void aiOutOfTimeFallsBackToShallowerSearch() {
        // giới hạn 0 ms: lượt tìm ở độ sâu đầy đủ bị dừng ngay, phải dùng kết quả độ sâu thấp hơn
        ChessEngine e = new ChessEngine();
        play(e, "e2e4", "e7e5", "g1f3", "b8c6");
        long start = System.currentTimeMillis();
        Move mv = ChessAI.findBestMove(e, Difficulty.MASTER, new java.util.Random(1), 0);
        assertNotNull(mv);
        assertTrue(e.legalMovesFrom(mv.from.r, mv.from.c).contains(mv.to));
        assertTrue("không được chờ lượt tìm sâu chạy xong", System.currentTimeMillis() - start < 3000);

        ChessEngine mate = new ChessEngine();
        mate.loadPosition(emptyRows("a8", "bk", "c7", "wk", "h1", "wq"), 'w');
        Move m = ChessAI.findBestMove(mate, Difficulty.MASTER, new java.util.Random(1), 0);
        assertNotNull("hết giờ vẫn phải thấy chiếu hết 1 nước", mate.movePiece(m.from.r, m.from.c, m.to.r, m.to.c).gameOver);
    }

    // ------------------------------------------------------------------
    //  Perft: đếm số nước đi hợp lệ theo độ sâu, so với số liệu chuẩn
    //  (https://www.chessprogramming.org/Perft_Results)
    // ------------------------------------------------------------------

    private static long perft(ChessEngine e, int depth) {
        char side = e.getTurn();
        List<Move> moves = e.allMovesFor(side);
        long nodes = 0;
        for (Move m : moves) {
            String piece = e.getBoard()[m.from.r][m.from.c];
            boolean promo = (piece.equals("wp") && m.to.r == 0) || (piece.equals("bp") && m.to.r == 7);
            char[] choices = promo ? new char[]{'q', 'r', 'b', 'n'} : new char[]{'q'};
            for (char choice : choices) {
                if (depth == 1) {
                    nodes++;
                    continue;
                }
                e.pushSnapshot();
                e.applyMoveSilent(m.from.r, m.from.c, m.to.r, m.to.c, choice);
                nodes += perft(e, depth - 1);
                e.popSnapshot();
            }
        }
        return nodes;
    }

    private static ChessEngine fromFen(String placement, char side, MovedFlags flags) {
        ChessEngine e = new ChessEngine();
        e.loadPosition(Puzzles.parseFen(placement), side, flags);
        return e;
    }

    @Test
    public void perftStartPosition() {
        ChessEngine e = new ChessEngine();
        assertEquals(20, perft(e, 1));
        assertEquals(400, perft(e, 2));
        assertEquals(8902, perft(e, 3));
        assertEquals(197281, perft(e, 4));
    }

    @Test
    public void perftKiwipete() {
        ChessEngine e = fromFen("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R", 'w', new MovedFlags());
        assertEquals(48, perft(e, 1));
        assertEquals(2039, perft(e, 2));
        assertEquals(97862, perft(e, 3));
    }

    @Test
    public void perftEnPassantAndPins() {
        MovedFlags none = new MovedFlags(true, true, true, true, true, true);
        ChessEngine e = fromFen("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8", 'w', none);
        assertEquals(14, perft(e, 1));
        assertEquals(191, perft(e, 2));
        assertEquals(2812, perft(e, 3));
        assertEquals(43238, perft(e, 4));
    }

    @Test
    public void perftPromotions() {
        // Trắng đã mất quyền nhập thành, Đen còn cả hai phía
        MovedFlags f = new MovedFlags(true, false, true, true, false, false);
        ChessEngine e = fromFen("r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1", 'w', f);
        assertEquals(6, perft(e, 1));
        assertEquals(264, perft(e, 2));
        assertEquals(9467, perft(e, 3));
    }

    @Test
    public void perftPosition5() {
        // Trắng còn nhập thành, Đen đã mất
        MovedFlags f = new MovedFlags(false, true, false, false, true, true);
        ChessEngine e = fromFen("rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R", 'w', f);
        assertEquals(44, perft(e, 1));
        assertEquals(1486, perft(e, 2));
        assertEquals(62379, perft(e, 3));
    }

    // ------------------------------------------------------------------
    //  Bộ sinh nước nhanh + make/unmake của AI phải khớp hoàn toàn với engine chuẩn
    // ------------------------------------------------------------------

    /** Chuỗi mô tả toàn bộ trạng thái cần khôi phục sau unmakeMove(). */
    private static String stateKey(ChessEngine e) {
        StringBuilder sb = new StringBuilder();
        for (String[] row : e.getBoard()) for (String p : row) sb.append(p).append(',');
        MovedFlags m = e.getMoved();
        sb.append(e.getTurn()).append(m.wk).append(m.bk).append(m.wr1).append(m.wr2).append(m.br1).append(m.br2);
        sb.append(e.getEnPassantTarget());
        return sb.toString();
    }

    private static int pseudoMovesSize(ChessEngine e, String piece, int r, int c) throws Exception {
        java.lang.reflect.Method m = ChessEngine.class.getDeclaredMethod("pseudoMoves", String.class, int.class, int.class);
        m.setAccessible(true);
        return ((List<?>) m.invoke(e, piece, r, c)).size();
    }

    /** Duyệt cây như perft nhưng bằng genLegal + makeMove/unmakeMove, so từng nút với allMovesFor. */
    private static long fastPerft(ChessEngine e, int depth) throws Exception {
        java.util.Set<Integer> expected = new java.util.HashSet<>();
        for (Move m : e.allMovesFor(e.getTurn())) {
            expected.add((m.from.r << 9) | (m.from.c << 6) | (m.to.r << 3) | m.to.c);
        }
        int[] buf = new int[256];
        int n = e.genLegal(buf, false);
        java.util.Set<Integer> actual = new java.util.HashSet<>();
        for (int i = 0; i < n; i++) actual.add(buf[i]);
        assertEquals("genLegal khác allMovesFor", expected, actual);
        assertEquals("trùng nước trong genLegal", expected.size(), n);
        assertEquals("hasLegalMoveFast sai", n > 0, e.hasLegalMoveFast());
        assertEquals("hasLegalMoveFast khác hasLegalMove", e.hasLegalMove(e.getTurn()), e.hasLegalMoveFast());

        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                String p = e.getBoard()[r][c];
                if (!p.equals(ChessEngine.EMPTY)) {
                    assertEquals("pseudoMobility sai tại " + r + "," + c, pseudoMovesSize(e, p, r, c), e.pseudoMobility(p, r, c));
                }
            }
        }
        if (depth == 0) return 1;

        long nodes = 0;
        int[] moves = java.util.Arrays.copyOf(buf, n);
        for (int code : moves) {
            String before = stateKey(e);
            e.makeMove(code >> 9, (code >> 6) & 7, (code >> 3) & 7, code & 7);
            nodes += fastPerft(e, depth - 1);
            e.unmakeMove();
            assertEquals("unmakeMove không khôi phục đúng trạng thái", before, stateKey(e));
        }
        return nodes;
    }

    private static final MovedFlags ALL_MOVED = new MovedFlags(true, true, true, true, true, true);

    @Test
    public void fastGeneratorMatchesEngineOnStartAndKiwipete() throws Exception {
        assertEquals(8902, fastPerft(new ChessEngine(), 3));
        MovedFlags none = new MovedFlags();
        ChessEngine k = fromFen("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R", 'w', none);
        assertEquals(97862, fastPerft(k, 3)); // độ sâu 3 chưa có nước phong cấp nên khớp số chuẩn
    }

    @Test
    public void fastGeneratorMatchesEngineOnEnPassantAndPins() throws Exception {
        ChessEngine e = fromFen("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8", 'w', ALL_MOVED);
        assertEquals(2812, fastPerft(e, 3));
    }

    @Test
    public void fastGeneratorMatchesEngineOnPromotionsAndCastling() throws Exception {
        MovedFlags f = new MovedFlags(true, false, true, true, false, false);
        ChessEngine e = fromFen("r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1", 'w', f);
        fastPerft(e, 3); // so sánh tập nước ở từng nút và khả năng hoàn tác (đếm nút khác perft chuẩn vì chỉ phong Hậu)
        MovedFlags p5 = new MovedFlags(false, true, false, false, true, true);
        fastPerft(fromFen("rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R", 'w', p5), 3);
    }

    @Test
    public void fastGeneratorMatchesEngineOnRandomGames() throws Exception {
        java.util.Random rnd = new java.util.Random(7);
        for (int game = 0; game < 25; game++) {
            ChessEngine e = new ChessEngine();
            for (int ply = 0; ply < 120 && e.getGameOver() == null; ply++) {
                fastPerft(e, 1);
                List<Move> moves = e.allMovesFor(e.getTurn());
                if (moves.isEmpty()) break;
                Move m = moves.get(rnd.nextInt(moves.size()));
                e.movePiece(m.from.r, m.from.c, m.to.r, m.to.c);
                if (e.getPendingPromotion() != null) e.promote('q');
            }
        }
    }
}
