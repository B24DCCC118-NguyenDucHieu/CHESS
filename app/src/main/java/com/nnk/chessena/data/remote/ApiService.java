package com.nnk.chessena.data.remote;

import java.util.List;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;

/** Các endpoint Spring Boot (cổng 8080) mà bản web đang gọi. */
public interface ApiService {

    @POST("api/auth/login")
    Call<LoginResponse> login(@Body LoginRequest body);

    @POST("api/auth/register")
    Call<UserDto> register(@Body RegisterRequest body);

    @GET("api/user/me")
    Call<UserDto> me();

    @GET("api/match/history/{username}")
    Call<List<MatchItem>> history(@Path("username") String username);

    @GET("api/match/ranking")
    Call<List<RankingItem>> ranking();

    @POST("api/match/result")
    Call<ResponseBody> postResult(@Body MatchResultRequest body);
}
