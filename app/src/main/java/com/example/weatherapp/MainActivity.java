package com.example.weatherapp;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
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

    // 请替换为你的和风天气 API 凭证
    public static final String API_HOST = "np6apvcawc.re.qweatherapi.com";
    public static final String API_KEY = "c5dada73c55d40cd962c9f6299d83496";

    private TextView tvCity, tvCurrentTemp, tvCondition, tvToday, tvTomorrow;
    private ImageView ivWeatherIcon;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private String currentCityName = "";
    private double currentLat = 0;
    private double currentLon = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 直接用代码设置背景色
        findViewById(android.R.id.content).setBackgroundColor(Color.parseColor("#2E3A46"));

        tvCity = findViewById(R.id.tv_city);
        tvCurrentTemp = findViewById(R.id.tv_current_temp);
        tvCondition = findViewById(R.id.tv_condition);
        tvToday = findViewById(R.id.tv_today);
        tvTomorrow = findViewById(R.id.tv_tomorrow);
        ivWeatherIcon = findViewById(R.id.iv_weather_icon);

        // 点击顶部城市名，跳转到搜索界面
        tvCity.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SearchActivity.class));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 每次回到主页，检查保存的城市信息并刷新
        loadSavedCityAndFetchWeather();
    }

    private void loadSavedCityAndFetchWeather() {
        SharedPreferences sp = getSharedPreferences("WeatherApp", Context.MODE_PRIVATE);
        String savedCity = sp.getString("city_name", "桂林市七星区");
        String savedLat = sp.getString("city_lat", "25.25");
        String savedLon = sp.getString("city_lon", "110.30");

        // 如果当前城市变了，或者第一次打开，才发起请求
        if (!savedCity.equals(currentCityName) || currentLat == 0) {
            currentCityName = savedCity;
            currentLat = Double.parseDouble(savedLat);
            currentLon = Double.parseDouble(savedLon);

            tvCity.setText(currentCityName);
            tvCondition.setText("正在获取天气...");
            tvCurrentTemp.setText("--");
            tvToday.setText("今日：-- / --°");
            tvTomorrow.setText("明天：--");

            fetchWeather(currentLat, currentLon);
        }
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
            return android.R.drawable.btn_star_big_on; 
        } else if (c >= 104) { 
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

    // 供 SearchActivity 复用的 TLS 方法
    public static X509TrustManager getTrustManager() {
        return new X509TrustManager() {
            @Override
            public void checkClientTrusted(java.security.cert.X509Certificate[] chain, String authType) throws CertificateException {}
            @Override
            public void checkServerTrusted(java.security.cert.X509Certificate[] chain, String authType) throws CertificateException {}
            @Override
            public java.security.cert.X509Certificate[] getAcceptedIssuers() { return new java.security.cert.X509Certificate[]{}; }
        };
    }

    public static SSLSocketFactory getCompatSSLSocketFactory() {
        try {
            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, new TrustManager[]{getTrustManager()}, new java.security.SecureRandom());
            return sslContext.getSocketFactory();
        } catch (Exception e) {
            return null;
        }
    }

    private OkHttpClient getCompatOkHttpClient() {
        try {
            SSLSocketFactory factory = getCompatSSLSocketFactory();
            if (factory != null) {
                return new OkHttpClient.Builder()
                        .sslSocketFactory(factory)
                        .build();
            }
            return new OkHttpClient();
        } catch (Exception e) {
            return new OkHttpClient();
        }
    }
}
