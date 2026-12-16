// Test luật cờ của socket server: node test/engine.test.js (hoặc npm test)
// Cùng các trường hợp với app/src/test/.../ChessEngineTest.java để 2 bên chắc chắn cùng luật.
const assert = require('assert');
const { ChessEngine, EMPTY } = require('../ChessEngine');

const ALL_MOVED = { wk: true, bk: true, wr1: true, wr2: true, br1: true, br2: true };
const FRESH = { wk: false, bk: false, wr1: false, wr2: false, br1: false, br2: false };

/** "e2" -> [6, 4] */
const sq = (s) => [8 - Number(s[1]), s.charCodeAt(0) - 97];

/** Bàn cờ trống rồi đặt quân: emptyRows("e8", "bk", "e1", "wk") */
function emptyRows(...pairs) {
  const rows = Array.from({ length: 8 }, () => Array(8).fill(EMPTY));
  for (let i = 0; i < pairs.length; i += 2) {
    const [r, c] = sq(pairs[i]);
    rows[r][c] = pairs[i + 1];
  }
  return rows;
}

function fromFen(placement) {
  return placement.split('/').map(rank => {
    const row = [];
    for (const ch of rank) {
      if (/\d/.test(ch)) for (let i = 0; i < Number(ch); i++) row.push(EMPTY);
      else row.push((ch === ch.toUpperCase() ? 'w' : 'b') + ch.toLowerCase());
    }
    return row;
  });
}

function engineAt(board, turn, moved = ALL_MOVED) {
  const e = new ChessEngine();
  e.loadPosition(board, turn, moved);
  return e;
}

function play(e, ...uci) {
  for (const m of uci) {
    const [fr, fc] = sq(m.slice(0, 2));
    const [tr, tc] = sq(m.slice(2, 4));
    const res = e.movePiece(fr, fc, tr, tc);
    assert.ok(res.valid, 'nước đi không hợp lệ: ' + m);
  }
}

function canMove(e, from, to) {
  const [fr, fc] = sq(from);
  const [tr, tc] = sq(to);
  return e.getMoves(e.board[fr][fc], fr, fc).some(([r, c]) => r === tr && c === tc);
}

const lastNotation = (e) => e.moveHistory[e.moveHistory.length - 1].notation;

function perft(e, depth) {
  const moves = e.allMovesFor(e.turn);
  let nodes = 0;
  for (const { from, to } of moves) {
    const piece = e.board[from[0]][from[1]];
    const promo = (piece === 'wp' && to[0] === 0) || (piece === 'bp' && to[0] === 7);
    for (const choice of promo ? ['q', 'r', 'b', 'n'] : ['q']) {
      if (depth === 1) { nodes++; continue; }
      e.pushSnapshot();
      e.applyMoveSilent(from[0], from[1], to[0], to[1], choice);
      nodes += perft(e, depth - 1);
      e.popSnapshot();
    }
  }
  return nodes;
}

const tests = {
  'khai cuộc có 20 nước': () => assert.strictEqual(new ChessEngine().allMovesFor('w').length, 20),

  'không đi 2 nước liên tiếp': () => {
    const e = new ChessEngine();
    play(e, 'e2e4');
    assert.ok(!e.movePiece(6, 3, 4, 3).valid);
  },

  'Fool\'s mate là chiếu hết': () => {
    const e = new ChessEngine();
    play(e, 'f2f3', 'e7e5', 'g2g4', 'd8h4');
    assert.strictEqual(e.gameOver.winner, 'Black');
    assert.strictEqual(e.gameOver.reason, 'checkmate');
    assert.strictEqual(lastNotation(e), 'Qh4#');
    assert.ok(!e.movePiece(6, 0, 5, 0).valid);
  },

  'bị chiếu thì phải đỡ': () => {
    const e = new ChessEngine();
    play(e, 'e2e4', 'f7f6', 'd1h5');
    assert.strictEqual(lastNotation(e), 'Qh5+');
    assert.strictEqual(e.gameOver, null);
    assert.ok(!canMove(e, 'a7', 'a6'));
    assert.ok(!canMove(e, 'e8', 'f7'));
    assert.ok(canMove(e, 'g7', 'g6'));
  },

  'pat là hoà': () => {
    const e = engineAt(emptyRows('h8', 'bk', 'f7', 'wk', 'g5', 'wq'), 'w');
    const r = e.movePiece(3, 6, 2, 6);
    assert.ok(r.valid);
    assert.strictEqual(r.gameOver.winner, null);
    assert.strictEqual(r.gameOver.reason, 'stalemate');
  },

  'quân bị ghim không đi được': () => {
    const e = engineAt(emptyRows('e1', 'wk', 'e2', 'wb', 'e8', 'br', 'a8', 'bk'), 'w');
    assert.strictEqual(e.getMoves('wb', 6, 4).length, 0);
  },

  'Vua không được đi vào ô bị chiếu': () => {
    const e = engineAt(emptyRows('e1', 'wk', 'd8', 'br', 'h8', 'bk'), 'w');
    assert.ok(!canMove(e, 'e1', 'd1'));
    assert.ok(!canMove(e, 'e1', 'd2'));
    assert.ok(canMove(e, 'e1', 'e2'));
    assert.ok(canMove(e, 'e1', 'f1'));
  },

  'không bao giờ ăn được Vua': () => {
    const e = engineAt(emptyRows('e1', 'wk', 'e2', 'wq', 'e8', 'bk'), 'w');
    assert.ok(!canMove(e, 'e2', 'e8'));
  },

  'bắt Tốt qua đường chỉ ngay sau khi Tốt đi 2 ô': () => {
    const e = new ChessEngine();
    play(e, 'e2e4', 'a7a6', 'e4e5', 'd7d5');
    assert.ok(canMove(e, 'e5', 'd6'));
    play(e, 'e5d6');
    assert.strictEqual(e.board[2][3], 'wp');
    assert.strictEqual(e.board[3][3], EMPTY);
    assert.strictEqual(lastNotation(e), 'exd6');
    assert.strictEqual(e.blackLost.length, 1);

    const f = new ChessEngine();
    play(f, 'e2e4', 'a7a6', 'e4e5', 'd7d5', 'h2h3', 'a6a5');
    assert.ok(!canMove(f, 'e5', 'd6'));
  },

  'bắt qua đường không được để lộ Vua': () => {
    const e = engineAt(emptyRows('h5', 'wk', 'e5', 'wp', 'd7', 'bp', 'a5', 'br', 'a8', 'bk'), 'b');
    play(e, 'd7d5');
    assert.ok(!canMove(e, 'e5', 'd6'));
  },

  'luật nhập thành': () => {
    assert.ok(!canMove(engineAt(emptyRows('e1', 'wk', 'h1', 'wr', 'f8', 'br', 'a8', 'bk'), 'w', FRESH), 'e1', 'g1'));
    assert.ok(!canMove(engineAt(emptyRows('e1', 'wk', 'h1', 'wr', 'e8', 'br', 'a8', 'bk'), 'w', FRESH), 'e1', 'g1'));
    const c = engineAt(emptyRows('e1', 'wk', 'a1', 'wr', 'b8', 'br', 'h8', 'bk'), 'w', FRESH);
    assert.ok(canMove(c, 'e1', 'c1'));
    const r = c.movePiece(7, 4, 7, 2);
    assert.deepStrictEqual(r.castle, { side: 'queenside' });
    assert.strictEqual(c.board[7][3], 'wr');
    const d = engineAt(emptyRows('e1', 'wk', 'h1', 'wr', 'h8', 'br', 'a8', 'bk'), 'b', FRESH);
    play(d, 'h8h1');
    assert.ok(d.moved.wr2);
  },

  'ký hiệu phân biệt 2 Mã': () => {
    const e = engineAt(emptyRows('b1', 'wn', 'f1', 'wn', 'e8', 'bk', 'e1', 'wk'), 'w');
    play(e, 'b1d2');
    assert.strictEqual(lastNotation(e), 'Nbd2');
  },

  'phong cấp chờ chọn quân, ký hiệu có chiếu': () => {
    const e = engineAt(emptyRows('a7', 'wp', 'h1', 'wk', 'h8', 'bk'), 'w');
    const r = e.movePiece(1, 0, 0, 0);
    assert.ok(r.valid && r.promotion);
    assert.deepStrictEqual(r.promotionPos, { r: 0, c: 0 });
    assert.strictEqual(e.promotionColor, 'w');
    // đang chờ chọn quân: bên kia chưa được đi
    assert.ok(!e.movePiece(0, 7, 1, 7).valid);
    assert.deepStrictEqual(e.getMoves('bk', 0, 7), []);
    assert.ok(!e.promote('k'));
    assert.ok(e.promote('q'));
    assert.ok(!e.promote('q'));
    assert.strictEqual(e.board[0][0], 'wq');
    assert.strictEqual(lastNotation(e), 'a8=Q+');
    assert.strictEqual(e.gameOver, null);
    assert.strictEqual(e.getTurn(), 'b');
  },

  'phong cấp chiếu hết': () => {
    const e = engineAt(emptyRows('a7', 'wp', 'g6', 'wk', 'h8', 'bk', 'b7', 'wr'), 'w');
    // a8=Q#: Xe b7 khoá hàng 7, Vua g6 canh g7/h7
    assert.ok(e.movePiece(1, 0, 0, 0).promotion);
    assert.ok(e.promote('q'));
    assert.strictEqual(e.gameOver && e.gameOver.reason, 'checkmate');
    assert.strictEqual(e.gameOver.winner, 'White');
    assert.strictEqual(lastNotation(e), 'a8=Q#');
  },

  'phong Mã (under-promotion) không chiếu': () => {
    const e = engineAt(emptyRows('a7', 'wp', 'b2', 'wp', 'h1', 'wk', 'h8', 'bk'), 'w');
    e.movePiece(1, 0, 0, 0);
    assert.ok(e.promote('n'));
    assert.strictEqual(e.board[0][0], 'wn');
    assert.strictEqual(lastNotation(e), 'a8=N');
    assert.strictEqual(e.getTurn(), 'b');
    assert.ok(e.movePiece(0, 7, 1, 7).valid);
  },

  'không đủ quân là hoà': () => {
    const e = engineAt(emptyRows('e1', 'wk', 'e8', 'bk', 'c3', 'wn', 'd5', 'bp'), 'w');
    const r = e.movePiece(5, 2, 3, 3);
    assert.strictEqual(r.gameOver.reason, 'insufficient');
  },

  'lặp thế cờ 3 lần là hoà': () => {
    const e = new ChessEngine();
    const cycle = ['g1f3', 'g8f6', 'f3g1', 'f6g8'];
    play(e, ...cycle);
    assert.strictEqual(e.gameOver, null);
    play(e, ...cycle);
    assert.strictEqual(e.gameOver.reason, 'repetition');
  },

  'luật 50 nước': () => {
    // nửa nước thứ 100 liên tiếp không ăn quân, không đi Tốt -> hoà
    const e = engineAt(emptyRows('a1', 'wk', 'h8', 'bk', 'c3', 'wr', 'f6', 'br'), 'w');
    e.halfmoveClock = 98;
    play(e, 'c3c4');
    assert.strictEqual(e.gameOver, null);
    play(e, 'f6f5');
    assert.strictEqual(e.gameOver && e.gameOver.reason, 'fifty');
  },

  'ghi lại nước đi dạng UCI (kể cả phong cấp)': () => {
    const e = new ChessEngine();
    play(e, 'e2e4', 'e7e5', 'g1f3');
    assert.deepStrictEqual(e.uciMoves, ['e2e4', 'e7e5', 'g1f3']);
    const p = engineAt(emptyRows('a7', 'wp', 'b2', 'wp', 'h1', 'wk', 'h8', 'bk'), 'w');
    p.movePiece(1, 0, 0, 0);
    p.promote('n');
    assert.deepStrictEqual(p.uciMoves, ['a7a8n']);
  },

  'perft thế cờ ban đầu': () => {
    const e = new ChessEngine();
    assert.deepStrictEqual([1, 2, 3, 4].map(d => perft(e, d)), [20, 400, 8902, 197281]);
  },

  'perft Kiwipete': () => {
    const e = engineAt(fromFen('r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R'), 'w', FRESH);
    assert.deepStrictEqual([1, 2, 3].map(d => perft(e, d)), [48, 2039, 97862]);
  },

  'perft bắt qua đường + ghim': () => {
    const e = engineAt(fromFen('8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8'), 'w', ALL_MOVED);
    assert.deepStrictEqual([1, 2, 3, 4].map(d => perft(e, d)), [14, 191, 2812, 43238]);
  },

  'perft phong cấp': () => {
    const e = engineAt(fromFen('r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1'), 'w',
      { wk: true, bk: false, wr1: true, wr2: true, br1: false, br2: false });
    assert.deepStrictEqual([1, 2, 3].map(d => perft(e, d)), [6, 264, 9467]);
  },

  'perft thế cờ 5': () => {
    const e = engineAt(fromFen('rnbq1k1r/pp1Pbppp/2p5/8/2B5/8/PPP1NnPP/RNBQK2R'), 'w',
      { wk: false, bk: true, wr1: false, wr2: false, br1: true, br2: true });
    assert.deepStrictEqual([1, 2, 3].map(d => perft(e, d)), [44, 1486, 62379]);
  }
};

let failed = 0;
for (const [name, fn] of Object.entries(tests)) {
  try {
    fn();
    console.log('PASS ', name);
  } catch (err) {
    failed++;
    console.log('FAIL ', name, '-', err.message);
  }
}
console.log(failed ? `${failed} test lỗi` : `Tất cả ${Object.keys(tests).length} test đều qua`);
process.exit(failed ? 1 : 0);
