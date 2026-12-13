package com.nnk.chessena.data.remote;

public class RankingItem {
    public long id;
    public String username;
    /** Server lưu Elo dạng số thực (vd 1215.26) nên dùng double, khi hiển thị thì làm tròn. */
    public double elo;
}
