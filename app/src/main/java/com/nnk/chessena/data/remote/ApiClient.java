package com.nnk.chessena.data.remote;

import com.nnk.chessena.BuildConfig;

import java.util.concurrent.TimeUnit;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class ApiClient {

    private ApiClient() {
    }

    /** Trả về JWT hiện tại (hoặc null nếu chưa đăng nhập). */
    public interface TokenProvider {
        String getToken();
    }

    public static ApiService create(TokenProvider tokenProvider) {
        Interceptor auth = chain -> {
            String token = tokenProvider.getToken();
            Request req = (token == null || token.trim().isEmpty())
                    ? chain.request()
                    : chain.request().newBuilder().header("Authorization", "Bearer " + token).build();
            return chain.proceed(req);
        };
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(BuildConfig.DEBUG ? HttpLoggingInterceptor.Level.BODY : HttpLoggingInterceptor.Level.NONE);

        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(auth)
                .addInterceptor(logging)
                // server miễn phí (Render) đang ngủ cần tới ~1 phút để dậy
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(75, TimeUnit.SECONDS)
                .build();

        return new Retrofit.Builder()
                .baseUrl(BuildConfig.API_BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(ApiService.class);
    }
}
