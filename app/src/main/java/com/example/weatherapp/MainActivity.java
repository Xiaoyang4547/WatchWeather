package com.example.weatherapp;

import android.app.Activity;
import android.content.Context;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.TextView;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.security.cert.CertificateException;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class MainActivity extends Activity {

    // TODO: 替换为你的和风天气 API Host（例如 abcxyz.qweatherapi.com）
    private static final String API_HOST = "np6apvcawc.re.qweatherapi.com";
    // TODO: 替换为你的 API KEY
    private static final String API_KEY = "c5dada73c55d40cd962c9f6299d83496";

    private TextView tvWeather;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        tvWeather = new TextView(this);
        tvWeather.setTextSize(20);
        tvWeather.setPadding(50, 50, 50, 50);
        setContentView(tvWeather);

        getLocationAndWeather();
    }

    private void getLocationAndWeather() {
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        try {
            Location location = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            if (location == null) {
                location = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            }

            if (location != null) {
                double lat = location.getLatitude();
                double lon = location.getLongitude();
                tvWeather.setText("正在获取天气...\n定位: " + lat + ", " + lon);
                fetchWeather(lat, lon);
            } else {
                tvWeather.setText("无法获取位置。请确保已开启定位并授予权限。");
                // 调试时可临时用固定坐标测试网络是否通
                // fetchWeather(39.92, 116.41);
            }
        } catch (SecurityException e) {
            tvWeather.setText("缺少定位权限");
        }
    }

    /**
     * 请求实时天气，成功后追加请求每日预报
     */
    private void fetchWeather(final double lat, final double lon) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    OkHttpClient client = getCompatOkHttpClient();
                    String url = "https://" + API_HOST + "/weather/v1/current/" + lat + "/" + lon;
                    Request request = new Request.Builder()
                            .url(url)
                            .addHeader("X-QW-Api-Key", API_KEY)
                            .build();

                    Response response = client.newCall(request).execute();
                    if (response.isSuccessful() && response.body() != null) {
                        String json = response.body().string();
                        parseAndShow(json);
                        fetchDailyForecast(lat, lon);
                    } else {
                        showError("实时天气请求失败: " + response.code());
                    }
                } catch (Exception e) {
                    Log.e("WeatherApp", "Real-time error", e);
                    showError("网络异常: " + e.getMessage());
                }
            }
        }).start();
    }

    /**
     * 请求每日预报（取今日和明日最高/最低温及天气状况）
     */
    private void fetchDailyForecast(final double lat, final double lon) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    OkHttpClient client = getCompatOkHttpClient();
                    String url = "https://" + API_HOST + "/weather/v1/daily/" + lat + "/" + lon;
                    Request request = new Request.Builder()
                            .url(url)
                            .addHeader("X-QW-Api-Key", API_KEY)
                            .build();

                    Response response = client.newCall(request).execute();
                    if (response.isSuccessful() && response.body() != null) {
                        String json = response.body().string();
                        parseDailyAndShow(json);
                    } else {
                        Log.e("WeatherApp", "Daily request failed: " + response.code());
                    }
                } catch (Exception e) {
                    Log.e("WeatherApp", "Daily error", e);
                }
            }
        }).start();
    }

    /**
     * 解析实时天气：天气状况 + 当前温度（四舍五入）
     */
    private void parseAndShow(String json) {
        try {
            JsonObject root = new JsonParser().parse(json).getAsJsonObject();
            JsonObject condition = root.getAsJsonObject("condition");
            JsonObject temperature = root.getAsJsonObject("temperature");

            if (condition != null && temperature != null) {
                String text = condition.get("text").getAsString();
                long temp = Math.round(temperature.get("value").getAsDouble());
                final String display = "天气状况：" + text + "\n当前温度：" + temp + "°C";
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        tvWeather.setText(display);
                    }
                });
            } else {
                showError("解析实时天气失败，请检查 API 返回格式");
            }
        } catch (Exception e) {
            Log.e("WeatherApp", "Parse real-time error", e);
            showError("JSON 解析错误: " + e.getMessage());
        }
    }

    /**
     * 解析每日预报：今日最高/最低温 + 明日天气状况与最高/最低温（均四舍五入）
     */
    private void parseDailyAndShow(String json) {
        try {
            JsonObject root = new JsonParser().parse(json).getAsJsonObject();
            JsonArray days = root.getAsJsonArray("days");
            if (days != null && days.size() >= 2) {
                // 今天：days[0]
                JsonObject today = days.get(0).getAsJsonObject();
                long todayMax = Math.round(today.getAsJsonObject("temperatureMax").get("value").getAsDouble());
                long todayMin = Math.round(today.getAsJsonObject("temperatureMin").get("value").getAsDouble());

                // 明天：days[1]
                JsonObject tomorrow = days.get(1).getAsJsonObject();
                long tomorrowMax = Math.round(tomorrow.getAsJsonObject("temperatureMax").get("value").getAsDouble());
                long tomorrowMin = Math.round(tomorrow.getAsJsonObject("temperatureMin").get("value").getAsDouble());
                String tomorrowText = tomorrow.getAsJsonObject("daytime")
                                             .getAsJsonObject("condition")
                                             .get("text").getAsString();

                final String todayLine = "今日：" + todayMin + "°C ~ " + todayMax + "°C";
                final String tomorrowLine = "明天：" + tomorrowText + " " + tomorrowMin + "°C ~ " + tomorrowMax + "°C";

                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        tvWeather.append("\n" + todayLine + "\n" + tomorrowLine);
                    }
                });
            } else {
                Log.e("WeatherApp", "Daily data not enough: " + (days == null ? "null" : days.size()));
            }
        } catch (Exception e) {
            Log.e("WeatherApp", "Parse daily error", e);
        }
    }

    private void showError(final String msg) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                tvWeather.setText(msg);
            }
        });
    }

    /**
     * 为 Android 4.4 配置支持 TLS 1.2 的 OkHttpClient
     */
    private OkHttpClient getCompatOkHttpClient() {
        try {
            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, new TrustManager[]{new X509TrustManager() {
                @Override
                public void checkClientTrusted(java.security.cert.X509Certificate[] chain, String authType) throws CertificateException {}
                @Override
                public void checkServerTrusted(java.security.cert.X509Certificate[] chain, String authType) throws CertificateException {}
                @Override
                public java.security.cert.X509Certificate[] getAcceptedIssuers() { return new java.security.cert.X509Certificate[]{}; }
            }}, new java.security.SecureRandom());

            SSLSocketFactory sslSocketFactory = sslContext.getSocketFactory();
            return new OkHttpClient.Builder()
                    .sslSocketFactory(sslSocketFactory)
                    .build();
        } catch (Exception e) {
            Log.e("WeatherApp", "TLS setup failed", e);
            return new OkHttpClient();
        }
    }
}