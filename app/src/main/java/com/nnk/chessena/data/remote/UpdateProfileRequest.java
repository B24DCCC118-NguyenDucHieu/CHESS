package com.nnk.chessena.data.remote;

/** Body của PUT api/user/me – sửa email / quốc tịch / năm sinh. */
public class UpdateProfileRequest {
    public final String email;
    public final String nationality;
    public final Integer birthYear;

    public UpdateProfileRequest(String email, String nationality, Integer birthYear) {
        this.email = email;
        this.nationality = nationality;
        this.birthYear = birthYear;
    }
}
