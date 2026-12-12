package com.nnk.chessena.engine;

import androidx.annotation.NonNull;

/** Một nước đi: từ ô [from] tới ô [to]. */
public final class Move {
    public final Square from;
    public final Square to;

    public Move(Square from, Square to) {
        this.from = from;
        this.to = to;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Move)) return false;
        Move m = (Move) o;
        return from.equals(m.from) && to.equals(m.to);
    }

    @Override
    public int hashCode() {
        return from.hashCode() * 64 + to.hashCode();
    }

    @NonNull
    @Override
    public String toString() {
        return from + " -> " + to;
    }
}
