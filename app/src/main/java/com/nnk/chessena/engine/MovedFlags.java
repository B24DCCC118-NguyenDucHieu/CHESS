package com.nnk.chessena.engine;

/** Cờ "đã di chuyển" dùng cho nhập thành – giống movedRef trong chess.tsx */
public final class MovedFlags {
    public boolean wk, bk, wr1, wr2, br1, br2;

    public MovedFlags() {
    }

    public MovedFlags(boolean wk, boolean bk, boolean wr1, boolean wr2, boolean br1, boolean br2) {
        this.wk = wk;
        this.bk = bk;
        this.wr1 = wr1;
        this.wr2 = wr2;
        this.br1 = br1;
        this.br2 = br2;
    }

    public MovedFlags copy() {
        return new MovedFlags(wk, bk, wr1, wr2, br1, br2);
    }
}
