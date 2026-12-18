package com.nnk.chessena.data.remote;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;

/** Các endpoint Spring Boot (cổng 8080). */
public interface ApiService {

    @POST("api/auth/login")
    Call<LoginResponse> login(@Body LoginRequest body);

    @POST("api/auth/register")
    Call<LoginResponse> register(@Body RegisterRequest body);

    @POST("api/user/change-password")
    Call<MessageResponse> changePassword(@Body ChangePasswordRequest body);

    @GET("api/user/me")
    Call<UserDto> me();

    @PUT("api/user/me")
    Call<UserDto> updateProfile(@Body UpdateProfileRequest body);

    @GET("api/match/history/{username}")
    Call<List<MatchItem>> history(@Path("username") String username);

    @GET("api/match/ranking")
    Call<List<RankingItem>> ranking();
}
