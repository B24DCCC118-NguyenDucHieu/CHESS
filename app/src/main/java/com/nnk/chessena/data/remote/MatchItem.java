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
    /** Lý do kết thúc (checkmate, resign...), null với ván cũ */
    public String reason;
    /** Các nước dạng "e2e4 e7e5 ...", null với ván đấu trước khi có chức năng xem lại */
    public String moves;
}
