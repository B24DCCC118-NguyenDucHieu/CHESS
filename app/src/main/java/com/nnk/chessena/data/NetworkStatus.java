package com.nnk.chessena.data;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

/** Kiểm tra máy có mạng không, để báo lỗi ngay thay vì chờ hết thời gian kết nối (~75 giây). */
public final class NetworkStatus {
    public static final String OFFLINE_MESSAGE = "Không có kết nối mạng. Hãy bật Wi-Fi hoặc dữ liệu di động rồi thử lại.";

    private NetworkStatus() {
    }

    public static boolean isOnline(Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getApplicationContext()
                .getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return true; // không kiểm tra được thì cứ thử gọi server
        Network network = cm.getActiveNetwork();
        if (network == null) return false;
        NetworkCapabilities caps = cm.getNetworkCapabilities(network);
        return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }
}
