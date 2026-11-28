package com.example.weatherapp;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.ImageView;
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

    // TODO: 替换为你的和风天气 API Host
    private static final String API_HOST = "np6apvcawc.re.qweatherapi.com";
    // TODO: 替换为你的 API KEY
    private static final String API_KEY = "c5dada73c55d40cd962c9f6299d83496";

    // 固定为桂林市七星区的经纬度
    private static final double LATITUDE = 25.25;
    private static final double LONGITUDE = 110.30;

    private TextView tvCurrentTemp, tvCondition, tvToday, tvTomorrow;
    private ImageView ivWeatherIcon;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 核心修复：直接用代码给根视图设置背景色，彻底绕过 AAPT 的 XML 颜色解析报错
        findViewById(android.R.id.content).setBackgroundColor(Color.parseColor("#2E3A46"));

        tvCurrentTemp = findViewById(R.id.tv_current_temp);
        tvCondition = findViewById(R.id.tv_condition);
        tvToday = findViewById(R.id.tv_today);
        tvTomorrow = findViewById(R.id.tv_tomorrow);
        ivWeatherIcon = findViewById(R.id.iv_weather_icon);

        fetchWeather(LATITUDE, LONGITUDE);
    }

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
                        showError("请求失败: " + response.code());
                    }
                } catch (Exception e) {
                    Log.e("WeatherApp", "Real-time error", e);
                    showError("网络异常");
                }
            }
        }).start();
    }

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
                    }
                } catch (Exception e) {
                    Log.e("WeatherApp", "Daily error", e);
                }
            }
        }).start();
    }

    private void parseAndShow(String json) {
        try {
            JsonObject root = new JsonParser().parse(json).getAsJsonObject();
            JsonObject condition = root.getAsJsonObject("condition");
            JsonObject temperature = root.getAsJsonObject("temperature");

            if (condition != null && temperature != null) {
                final String text = condition.get("text").getAsString();
                final String code = condition.get("code").getAsString();
                final long temp = Math.round(temperature.get("value").getAsDouble());

                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        tvCurrentTemp.setText(temp + "°");
                        tvCondition.setText(text);
                        ivWeatherIcon.setImageResource(getWeatherIconRes(code));
                    }
                });
            }
        } catch (Exception e) {
            Log.e("WeatherApp", "Parse error", e);
            showError("数据异常");
        }
    }

    private void parseDailyAndShow(String json) {
        try {
            JsonObject root = new JsonParser().parse(json).getAsJsonObject();
            JsonArray days = root.getAsJsonArray("days");
            if (days != null && days.size() >= 2) {
                JsonObject today = days.get(0).getAsJsonObject();
                final long todayMax = Math.round(today.getAsJsonObject("temperatureMax").get("value").getAsDouble());
                final long todayMin = Math.round(today.getAsJsonObject("temperatureMin").get("value").getAsDouble());

                JsonObject tomorrow = days.get(1).getAsJsonObject();
                final long tomorrowMax = Math.round(tomorrow.getAsJsonObject("temperatureMax").get("value").getAsDouble());
                final long tomorrowMin = Math.round(tomorrow.getAsJsonObject("temperatureMin").get("value").getAsDouble());
                final String tomorrowText = tomorrow.getAsJsonObject("daytime")
                                             .getAsJsonObject("condition")
                                             .get("text").getAsString();

                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        tvToday.setText("今日 " + todayMin + "° / " + todayMax + "°");
                        tvTomorrow.setText("明天 " + tomorrowText + " " + tomorrowMin + "° / " + tomorrowMax + "°");
                    }
                });
            }
        } catch (Exception e) {
            Log.e("WeatherApp", "Parse daily error", e);
        }
    }

    private int getWeatherIconRes(String code) {
        int c = Integer.parseInt(code);
        if (c >= 100 && c <= 103) { 
            // 晴、多云
            return android.R.drawable.btn_star_big_on; 
        } else if (c >= 104) { 
            // 阴雨雪等（换用 Android 4.4 自带的列表图标代替云朵）
            return android.R.drawable.ic_menu_sort_by_size;   
        }
        return android.R.drawable.ic_menu_compass;     
    }
    
    private void showError(final String msg) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                tvCondition.setText(msg);
            }
        });
    }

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