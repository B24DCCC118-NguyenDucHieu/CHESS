package com.nnk.chessena.data.remote;

public class MatchItem {
    public long id;
    public String playerWhiteUsername;
    public String playerBlackUsername;
    /** Server lưu Elo dạng số thực (vd 1215.26) nên dùng double, khi hiển thị thì làm tròn. */
    public double whiteEloBefore;
    public double whiteEloAfter;
    public double blackEloBefore;
    public double blackEloAfter;
    public String result;
    public String playedAt;
}
