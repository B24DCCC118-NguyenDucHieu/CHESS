// ChessEngine.js – luật cờ vua chuẩn (FIDE), cùng logic với app (engine/ChessEngine.java):
//  - nước đi hợp lệ: không được để Vua của mình bị chiếu, Vua không bao giờ bị ăn;
//  - chiếu hết = thắng, hết nước đi mà không bị chiếu (pat) = hoà;
//  - bắt Tốt qua đường, nhập thành đúng luật (Vua không bị chiếu, không đi qua / vào ô bị tấn công);
//  - hoà: không đủ quân để chiếu hết, luật 50 nước, lặp lại thế cờ 3 lần.
//  - Online: Tốt tới hàng cuối tự động phong Hậu.
// Bàn cờ: board[row][col] = màu ('w'/'b') + loại quân ('p','r','n','b','q','k'), ô trống "__";
// hàng 0 là phía Đen, hàng 7 là phía Trắng.

const EMPTY = '__';
const INITIAL_BOARD = [
  ['br', 'bn', 'bb', 'bq', 'bk', 'bb', 'bn', 'br'],
  ['bp', 'bp', 'bp', 'bp', 'bp', 'bp', 'bp', 'bp'],
  [EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY],
  [EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY],
  [EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY],
  [EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY],
  ['wp', 'wp', 'wp', 'wp', 'wp', 'wp', 'wp', 'wp'],
  ['wr', 'wn', 'wb', 'wq', 'wk', 'wb', 'wn', 'wr']
];

const ROOK_DIRS = [[1, 0], [-1, 0], [0, 1], [0, -1]];
const BISHOP_DIRS = [[1, 1], [-1, -1], [1, -1], [-1, 1]];
const QUEEN_DIRS = ROOK_DIRS.concat(BISHOP_DIRS);
const KNIGHT_JUMPS = [[2, 1], [2, -1], [-2, 1], [-2, -1], [1, 2], [1, -2], [-1, 2], [-1, -2]];
const FILES = 'abcdefgh';
const RANKS = '87654321';
/** Luật 50 nước: 100 nửa nước không ăn quân và không đi Tốt thì hoà */
const FIFTY_MOVE_HALFMOVES = 100;

const opposite = (color) => (color === 'w' ? 'b' : 'w');
const colorName = (color) => (color === 'w' ? 'White' : 'Black');
const copyBoard = (b) => b.map(row => row.slice());

class ChessEngine {
  constructor() {
    this.reset();
  }

  reset() {
    this.loadPosition(INITIAL_BOARD, 'w', { wk: false, bk: false, wr1: false, wr2: false, br1: false, br2: false });
  }

  /** Nạp một thế cờ bất kỳ (dùng cho test) */
  loadPosition(board, turn, moved, enPassant = null) {
    this.board = copyBoard(board);
    this.turn = turn;
    this.moved = { ...moved };
    this.enPassant = enPassant; // ô mà Tốt vừa đi 2 ô đã bước qua: [r, c] hoặc null
    this.halfmoveClock = 0;
    this.positionCounts = new Map();
    this.moveHistory = [];
    this.uciMoves = []; // nước đi dạng "e2e4" / "a7a8q" để lưu lại và xem lại ván
    this.whiteLost = [];
    this.blackLost = [];
    this.gameOver = null;
    this.pendingPromotion = null; // { r, c } khi Tốt vừa tới hàng cuối, chờ promote()
    this.promotionColor = null;
    this.snapshots = [];
    this.recordPosition();
  }

  getBoard() { return copyBoard(this.board); }
  getTurn() { return this.turn; }

  inBounds(r, c) {
    return Number.isInteger(r) && Number.isInteger(c) && r >= 0 && r < 8 && c >= 0 && c < 8;
  }

  isPiece(r, c, color, type) {
    if (!this.inBounds(r, c)) return false;
    const p = this.board[r][c];
    return p[0] === color && p[1] === type;
  }

  // ------------------------------------------------------------------
  //  Ô bị tấn công / chiếu
  // ------------------------------------------------------------------

  /** Ô (r,c) có đang bị quân màu [by] tấn công không */
  isSquareAttacked(r, c, by) {
    const pawnRow = by === 'w' ? r + 1 : r - 1;
    if (this.isPiece(pawnRow, c - 1, by, 'p') || this.isPiece(pawnRow, c + 1, by, 'p')) return true;
    for (const [dr, dc] of KNIGHT_JUMPS) if (this.isPiece(r + dr, c + dc, by, 'n')) return true;
    for (const [dr, dc] of QUEEN_DIRS) if (this.isPiece(r + dr, c + dc, by, 'k')) return true;
    for (const [dr, dc] of ROOK_DIRS) if (this.rayHits(r, c, dr, dc, by, 'r')) return true;
    for (const [dr, dc] of BISHOP_DIRS) if (this.rayHits(r, c, dr, dc, by, 'b')) return true;
    return false;
  }

  /** Quân đầu tiên gặp theo hướng (dr,dc) có phải [slider] hoặc Hậu màu [by] không */
  rayHits(r, c, dr, dc, by, slider) {
    let row = r + dr, col = c + dc;
    while (this.inBounds(row, col)) {
      const p = this.board[row][col];
      if (p !== EMPTY) return p[0] === by && (p[1] === slider || p[1] === 'q');
      row += dr; col += dc;
    }
    return false;
  }

  kingSquare(color) {
    const king = color + 'k';
    for (let r = 0; r < 8; r++) for (let c = 0; c < 8; c++) if (this.board[r][c] === king) return [r, c];
    return null;
  }

  isKingUnderAttack(color) {
    const k = this.kingSquare(color);
    return k !== null && this.isSquareAttacked(k[0], k[1], opposite(color));
  }

  // ------------------------------------------------------------------
  //  Sinh nước đi
  // ------------------------------------------------------------------

  /** Đúng cách đi của quân nhưng chưa kiểm tra Vua bị chiếu, chưa có nhập thành */
  pseudoMoves(piece, r, c) {
    const moves = [];
    if (!piece || piece.length < 2 || piece === EMPTY || !this.inBounds(r, c)) return moves;
    const type = piece[1];
    const color = piece[0];
    const board = this.board;
    const isEmpty = (rr, cc) => this.inBounds(rr, cc) && board[rr][cc] === EMPTY;
    const isEnemy = (rr, cc) => this.inBounds(rr, cc) && board[rr][cc] !== EMPTY && board[rr][cc][0] !== color;
    const ray = (dr, dc, repeat) => {
      let row = r + dr, col = c + dc;
      while (this.inBounds(row, col)) {
        if (isEmpty(row, col)) moves.push([row, col]);
        else { if (isEnemy(row, col)) moves.push([row, col]); break; }
        if (!repeat) break;
        row += dr; col += dc;
      }
    };

    switch (type) {
      case 'p': {
        const dir = color === 'w' ? -1 : 1;
        const startRow = color === 'w' ? 6 : 1;
        const one = r + dir;
        if (isEmpty(one, c)) {
          moves.push([one, c]);
          const two = r + 2 * dir;
          if (r === startRow && isEmpty(two, c)) moves.push([two, c]);
        }
        for (const dc of [-1, 1]) {
          const nr = r + dir, nc = c + dc;
          if (!this.inBounds(nr, nc)) continue;
          if (isEnemy(nr, nc)) moves.push([nr, nc]);
          else if (this.enPassant && color === this.turn && this.enPassant[0] === nr && this.enPassant[1] === nc) {
            moves.push([nr, nc]);
          }
        }
        break;
      }
      case 'r': ROOK_DIRS.forEach(([dr, dc]) => ray(dr, dc, true)); break;
      case 'b': BISHOP_DIRS.forEach(([dr, dc]) => ray(dr, dc, true)); break;
      case 'q': QUEEN_DIRS.forEach(([dr, dc]) => ray(dr, dc, true)); break;
      case 'k': QUEEN_DIRS.forEach(([dr, dc]) => ray(dr, dc, false)); break;
      case 'n':
        for (const [dr, dc] of KNIGHT_JUMPS) {
          const nr = r + dr, nc = c + dc;
          if (isEmpty(nr, nc) || isEnemy(nr, nc)) moves.push([nr, nc]);
        }
        break;
      default: break;
    }
    return moves;
  }

  /** Thử đi (fr,fc)->(tr,tc) rồi xem Vua màu [color] có bị chiếu không, sau đó trả bàn cờ về như cũ */
  leavesKingInCheck(fr, fc, tr, tc, color, kingSq) {
    const board = this.board;
    const piece = board[fr][fc];
    const target = board[tr][tc];
    let kr, kc;
    if (piece[1] === 'k') { kr = tr; kc = tc; }
    else if (kingSq) { [kr, kc] = kingSq; }
    else return false; // không có Vua -> không thể bị chiếu

    const epCapture = piece[1] === 'p' && fc !== tc && target === EMPTY;
    let epPawn = null;
    if (epCapture) { epPawn = board[fr][tc]; board[fr][tc] = EMPTY; }
    board[tr][tc] = piece;
    board[fr][fc] = EMPTY;

    const attacked = this.isSquareAttacked(kr, kc, opposite(color));

    board[fr][fc] = piece;
    board[tr][tc] = target;
    if (epCapture) board[fr][tc] = epPawn;
    return attacked;
  }

  /** Điều kiện nhập thành của bên có Vua ở hàng [row] (7 = Trắng, 0 = Đen); side: 'kingside' | 'queenside' */
  canCastle(row, side) {
    let color;
    if (row === 7) color = 'w';
    else if (row === 0) color = 'b';
    else return false;
    const m = this.moved;
    const kingMoved = color === 'w' ? m.wk : m.bk;
    const rookMoved = side === 'kingside' ? (color === 'w' ? m.wr2 : m.br2) : (color === 'w' ? m.wr1 : m.br1);
    if (kingMoved || rookMoved) return false;

    const b = this.board[row];
    const king = color + 'k', rook = color + 'r';
    if (b[4] !== king) return false;
    const enemy = opposite(color);
    if (side === 'kingside') {
      if (b[7] !== rook || b[5] !== EMPTY || b[6] !== EMPTY) return false;
      return !this.isSquareAttacked(row, 4, enemy) && !this.isSquareAttacked(row, 5, enemy)
        && !this.isSquareAttacked(row, 6, enemy);
    }
    if (b[0] !== rook || b[1] !== EMPTY || b[2] !== EMPTY || b[3] !== EMPTY) return false;
    return !this.isSquareAttacked(row, 4, enemy) && !this.isSquareAttacked(row, 3, enemy)
      && !this.isSquareAttacked(row, 2, enemy);
  }

  legalMoves(piece, r, c, kingSq) {
    const color = piece[0];
    const moves = [];
    for (const [tr, tc] of this.pseudoMoves(piece, r, c)) {
      const target = this.board[tr][tc];
      if (target !== EMPTY && target[1] === 'k') continue; // Vua không bao giờ bị ăn
      if (!this.leavesKingInCheck(r, c, tr, tc, color, kingSq)) moves.push([tr, tc]);
    }
    if (piece[1] === 'k' && c === 4) {
      if (this.canCastle(r, 'kingside')) moves.push([r, 6]);
      if (this.canCastle(r, 'queenside')) moves.push([r, 2]);
    }
    return moves;
  }

  /** Các ô quân [piece] ở (r,c) đi tới được (đã loại nước để Vua bị chiếu) – dạng [[r, c], ...] */
  getMoves(piece, r, c) {
    if (this.gameOver || this.pendingPromotion) return [];
    if (!piece || piece.length < 2 || piece === EMPTY || !this.inBounds(r, c)) return [];
    return this.legalMoves(piece, r, c, this.kingSquare(piece[0]));
  }

  /** Mọi nước hợp lệ của bên [color]: [{ from: [r,c], to: [r,c] }] */
  allMovesFor(color = this.turn) {
    const res = [];
    const king = this.kingSquare(color);
    for (let r = 0; r < 8; r++) {
      for (let c = 0; c < 8; c++) {
        const p = this.board[r][c];
        if (p !== EMPTY && p[0] === color) {
          for (const to of this.legalMoves(p, r, c, king)) res.push({ from: [r, c], to });
        }
      }
    }
    return res;
  }

  /** Bên [color] còn nước đi hợp lệ nào không (nhập thành chỉ hợp lệ khi Vua còn nước khác nên không cần xét) */
  hasLegalMove(color) {
    const king = this.kingSquare(color);
    for (let r = 0; r < 8; r++) {
      for (let c = 0; c < 8; c++) {
        const p = this.board[r][c];
        if (p === EMPTY || p[0] !== color) continue;
        for (const [tr, tc] of this.pseudoMoves(p, r, c)) {
          const target = this.board[tr][tc];
          if (target !== EMPTY && target[1] === 'k') continue;
          if (!this.leavesKingInCheck(r, c, tr, tc, color, king)) return true;
        }
      }
    }
    return false;
  }

  // ------------------------------------------------------------------
  //  Thực hiện nước đi
  // ------------------------------------------------------------------

  /** Cập nhật bàn cờ, quyền nhập thành, ô bắt qua đường; trả về quân bị ăn (EMPTY nếu không có) */
  applyMoveCore(fr, fc, tr, tc) {
    const board = this.board;
    const piece = board[fr][fc];
    let captured = board[tr][tc];
    const color = piece[0], type = piece[1];

    if (type === 'p' && fc !== tc && captured === EMPTY) { // bắt Tốt qua đường
      captured = board[fr][tc];
      board[fr][tc] = EMPTY;
    }
    if (type === 'k' && Math.abs(tc - fc) === 2) { // nhập thành: dời Xe
      if (tc === 6) { board[tr][5] = board[tr][7]; board[tr][7] = EMPTY; }
      else { board[tr][3] = board[tr][0]; board[tr][0] = EMPTY; }
    }
    board[tr][tc] = piece;
    board[fr][fc] = EMPTY;

    const m = this.moved;
    if (type === 'k') { if (color === 'w') m.wk = true; else m.bk = true; }
    // Xe rời ô gốc, hoặc bị ăn ngay tại ô gốc -> mất quyền nhập thành phía đó
    if ((fr === 7 && fc === 0) || (tr === 7 && tc === 0)) m.wr1 = true;
    if ((fr === 7 && fc === 7) || (tr === 7 && tc === 7)) m.wr2 = true;
    if ((fr === 0 && fc === 0) || (tr === 0 && tc === 0)) m.br1 = true;
    if ((fr === 0 && fc === 7) || (tr === 0 && tc === 7)) m.br2 = true;

    this.enPassant = (type === 'p' && Math.abs(tr - fr) === 2) ? [(fr + tr) / 2, fc] : null;
    return captured;
  }

  static isPromotionMove(piece, toRow) {
    return (piece === 'wp' && toRow === 0) || (piece === 'bp' && toRow === 7);
  }

  movePiece(fromRow, fromCol, toRow, toCol) {
    const invalid = { valid: false, captured: undefined, promotion: false, promotionPos: null, castle: null, gameOver: null, notation: undefined };
    if (this.gameOver || this.pendingPromotion) return invalid;
    if (!this.inBounds(fromRow, fromCol) || !this.inBounds(toRow, toCol)) return invalid;
    const piece = this.board[fromRow][fromCol];
    if (!piece || piece === EMPTY || piece[0] !== this.turn) return invalid;
    if (!this.getMoves(piece, fromRow, fromCol).some(([r, c]) => r === toRow && c === toCol)) return invalid;

    const mover = this.turn;
    let notation = this.notationFor(fromRow, fromCol, toRow, toCol, piece);
    let castle = null;
    if (piece[1] === 'k' && Math.abs(toCol - fromCol) === 2) castle = { side: toCol === 6 ? 'kingside' : 'queenside' };

    const captured = this.applyMoveCore(fromRow, fromCol, toRow, toCol);
    const sqName = (r, c) => String.fromCharCode(97 + c) + (8 - r);
    this.uciMoves.push(sqName(fromRow, fromCol) + sqName(toRow, toCol));
    if (captured !== EMPTY) (captured[0] === 'w' ? this.whiteLost : this.blackLost).push(captured);
    this.halfmoveClock = (piece[1] === 'p' || captured !== EMPTY) ? 0 : this.halfmoveClock + 1;
    this.turn = opposite(mover);

    // Tốt tới hàng cuối: chờ người chơi chọn quân (promote()) rồi mới xét chiếu / chiếu hết
    if (ChessEngine.isPromotionMove(piece, toRow)) {
      this.moveHistory.push({ notation, color: mover });
      this.pendingPromotion = { r: toRow, c: toCol };
      this.promotionColor = mover;
      return { valid: true, captured, promotion: true, promotionPos: { ...this.pendingPromotion }, castle, gameOver: null, notation };
    }

    notation += this.finishMove(mover);
    this.moveHistory.push({ notation, color: mover });
    return { valid: true, captured, promotion: false, promotionPos: null, castle, gameOver: this.gameOver, notation };
  }

  /** Chọn quân phong cấp: 'q' | 'r' | 'b' | 'n'. Trả về false nếu không có Tốt nào đang chờ. */
  promote(newPiece) {
    const pos = this.pendingPromotion;
    if (!pos || typeof newPiece !== 'string' || !'qrbn'.includes(newPiece) || newPiece.length !== 1) return false;
    const color = this.promotionColor;
    this.board[pos.r][pos.c] = color + newPiece;
    this.uciMoves[this.uciMoves.length - 1] += newPiece;
    this.pendingPromotion = null;
    this.promotionColor = null;
    const last = this.moveHistory[this.moveHistory.length - 1];
    last.notation += '=' + newPiece.toUpperCase();
    last.notation += this.finishMove(color);
    return true;
  }

  /** Sau nước đi ([turn] đã là bên tiếp theo): xét chiếu hết / pat / hoà; trả về "+", "#" hoặc "" */
  finishMove(mover) {
    const occurrences = this.recordPosition();
    const inCheck = this.isKingUnderAttack(this.turn);
    if (!this.hasLegalMove(this.turn)) {
      if (inCheck) {
        this.gameOver = { winner: colorName(mover), reason: 'checkmate', message: `${colorName(mover)} wins by checkmate` };
        return '#';
      }
      this.gameOver = { winner: null, reason: 'stalemate', message: 'Draw by stalemate' };
      return '';
    }
    if (this.insufficientMaterial()) {
      this.gameOver = { winner: null, reason: 'insufficient', message: 'Draw by insufficient material' };
    } else if (this.halfmoveClock >= FIFTY_MOVE_HALFMOVES) {
      this.gameOver = { winner: null, reason: 'fifty', message: 'Draw by fifty-move rule' };
    } else if (occurrences >= 3) {
      this.gameOver = { winner: null, reason: 'repetition', message: 'Draw by threefold repetition' };
    }
    return inCheck ? '+' : '';
  }

  // ------------------------------------------------------------------
  //  Luật hoà
  // ------------------------------------------------------------------

  /** Không bên nào đủ quân chiếu hết: K-K, K+Mã/Tượng-K, hoặc chỉ còn Tượng cùng màu ô */
  insufficientMaterial() {
    let minors = 0, onlyBishops = true, bishopSquareColor = -1, sameBishopColor = true;
    for (let r = 0; r < 8; r++) {
      for (let c = 0; c < 8; c++) {
        const p = this.board[r][c];
        if (p === EMPTY || p[1] === 'k') continue;
        if (p[1] === 'p' || p[1] === 'r' || p[1] === 'q') return false;
        minors++;
        if (p[1] === 'n') onlyBishops = false;
        else {
          const sc = (r + c) % 2;
          if (bishopSquareColor === -1) bishopSquareColor = sc;
          else if (bishopSquareColor !== sc) sameBishopColor = false;
        }
      }
    }
    if (minors <= 1) return true;
    return onlyBishops && sameBishopColor;
  }

  castleRightFlag(row, color, kingMoved, rookMoved, rookCol) {
    return !kingMoved && !rookMoved && this.board[row][4] === color + 'k' && this.board[row][rookCol] === color + 'r' ? '1' : '0';
  }

  canCaptureEnPassant() {
    const [er, ec] = this.enPassant;
    const pawnRow = this.turn === 'w' ? er + 1 : er - 1;
    const king = this.kingSquare(this.turn);
    for (const dc of [-1, 1]) {
      const pc = ec + dc;
      if (this.isPiece(pawnRow, pc, this.turn, 'p') && !this.leavesKingInCheck(pawnRow, pc, er, ec, this.turn, king)) return true;
    }
    return false;
  }

  /** Khoá nhận dạng thế cờ: quân + bên đi + quyền nhập thành + ô bắt qua đường (nếu thật sự bắt được) */
  positionKey() {
    const m = this.moved;
    let key = this.board.map(row => row.join('')).join('') + this.turn;
    key += this.castleRightFlag(7, 'w', m.wk, m.wr2, 7) + this.castleRightFlag(7, 'w', m.wk, m.wr1, 0);
    key += this.castleRightFlag(0, 'b', m.bk, m.br2, 7) + this.castleRightFlag(0, 'b', m.bk, m.br1, 0);
    if (this.enPassant && this.canCaptureEnPassant()) key += this.enPassant[0] + '' + this.enPassant[1];
    return key;
  }

  /** Ghi nhận thế cờ hiện tại, trả về số lần nó đã xuất hiện */
  recordPosition() {
    const key = this.positionKey();
    const n = (this.positionCounts.get(key) || 0) + 1;
    this.positionCounts.set(key, n);
    return n;
  }

  // ------------------------------------------------------------------
  //  Dùng cho test (perft): đi quân không ghi lịch sử, có hoàn tác
  // ------------------------------------------------------------------
  pushSnapshot() {
    this.snapshots.push({ board: copyBoard(this.board), moved: { ...this.moved }, turn: this.turn, enPassant: this.enPassant });
  }

  popSnapshot() {
    const s = this.snapshots.pop();
    if (!s) return;
    this.board = s.board; this.moved = s.moved; this.turn = s.turn; this.enPassant = s.enPassant;
  }

  applyMoveSilent(fr, fc, tr, tc, promoteTo = 'q') {
    const piece = this.board[fr][fc];
    this.applyMoveCore(fr, fc, tr, tc);
    if (ChessEngine.isPromotionMove(piece, tr)) this.board[tr][tc] = piece[0] + promoteTo;
    this.turn = opposite(this.turn);
  }

  // ------------------------------------------------------------------
  //  Ký hiệu nước đi
  // ------------------------------------------------------------------

  /** Ký hiệu có phân biệt khi hai quân cùng loại cùng tới được một ô: "Nbd7", "exd6", "O-O"... */
  notationFor(fr, fc, tr, tc, piece) {
    const type = piece[1];
    if (type === 'k' && Math.abs(tc - fc) === 2) return tc === 6 ? 'O-O' : 'O-O-O';
    const capture = this.board[tr][tc] !== EMPTY || (type === 'p' && fc !== tc);
    let s = '';
    if (type === 'p') {
      if (capture) s += FILES[fc];
    } else {
      s += type.toUpperCase();
      if (type !== 'k') {
        let ambiguous = false, sameFile = false, sameRank = false;
        for (let r = 0; r < 8; r++) {
          for (let c = 0; c < 8; c++) {
            if ((r === fr && c === fc) || this.board[r][c] !== piece) continue;
            if (this.getMoves(piece, r, c).some(([mr, mc]) => mr === tr && mc === tc)) {
              ambiguous = true;
              if (c === fc) sameFile = true;
              if (r === fr) sameRank = true;
            }
          }
        }
        if (ambiguous) {
          if (!sameFile) s += FILES[fc];
          else if (!sameRank) s += RANKS[fr];
          else s += FILES[fc] + RANKS[fr];
        }
      }
    }
    if (capture) s += 'x';
    return s + FILES[tc] + RANKS[tr];
  }
}

module.exports = { ChessEngine, EMPTY };
