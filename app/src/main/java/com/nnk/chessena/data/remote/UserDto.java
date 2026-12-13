package com.nnk.chessena.data.remote;

public class UserDto {
    public Long id;
    public String username;
    public String email;
    public String nationality;
    public Integer birthYear;
    /** Server lưu Elo dạng số thực (vd 1215.26) nên dùng double, khi hiển thị thì làm tròn. */
    public Double elo;
    public String role;
}
