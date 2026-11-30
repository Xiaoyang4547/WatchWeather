package com.example.weatherapp;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.TextView;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class HourlyActivity extends Activity {

    private ListView lvHourly;
    private List<JsonObject> hourlyData = new ArrayList<>();
    private HourlyAdapter adapter;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hourly);
        findViewById(android.R.id.content).setBackgroundColor(Color.parseColor("#2E3A46"));

        lvHourly = findViewById(R.id.lv_hourly);
        adapter = new HourlyAdapter();
        lvHourly.setAdapter(adapter);

        // 接收经纬度
        double lat = getIntent().getDoubleExtra("lat", 25.25);
        double lon = getIntent().getDoubleExtra("lon", 110.30);

        fetchHourlyWeather(lat, lon);
    }

    private void fetchHourlyWeather(final double lat, final double lon) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    OkHttpClient client = MainActivity.getCompatOkHttpClientForActivity();
                    // 请求12小时，返回本地时间
                    String url = "https://" + MainActivity.API_HOST + "/weather/v1/hourly/" + lat + "/" + lon + "?hours=12&localTime=true";
                    Request request = new Request.Builder()
                            .url(url)
                            .addHeader("X-QW-Api-Key", MainActivity.API_KEY)
                            .build();

                    Response response = client.newCall(request).execute();
                    if (response.isSuccessful() && response.body() != null) {
                        String json = response.body().string();
                        JsonObject root = new JsonParser().parse(json).getAsJsonObject();
                        JsonArray hours = root.getAsJsonArray("hours");

                        if (hours != null) {
                            for (int i = 0; i < hours.size(); i++) {
                                hourlyData.add(hours.get(i).getAsJsonObject());
                            }
                        }

                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                adapter.notifyDataSetChanged();
                            }
                        });
                    }
                } catch (Exception e) {
                    Log.e("WeatherApp", "Hourly error", e);
                }
            }
        }).start();
    }

    private class HourlyAdapter extends BaseAdapter {
        @Override
        public int getCount() { return hourlyData.size(); }
        @Override
        public Object getItem(int position) { return hourlyData.get(position); }
        @Override
        public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(HourlyActivity.this).inflate(android.R.layout.simple_list_item_2, parent, false);
                TextView text1 = convertView.findViewById(android.R.id.text1);
                TextView text2 = convertView.findViewById(android.R.id.text2);
                text1.setTextColor(Color.WHITE);
                text2.setTextColor(Color.parseColor("#B0BEC5"));
            }

            JsonObject hour = hourlyData.get(position);
            TextView text1 = convertView.findViewById(android.R.id.text1);
            TextView text2 = convertView.findViewById(android.R.id.text2);

            try {
                // 服务器返回的格式通常是："2024-05-31T11:00+08:00"
                String timeStr = hour.get("forecastTime").getAsString();
                
                // 最简单的做法：直接截取 T 后面的前 5 个字符（即 HH:mm）
                String displayTime = "未知时间";
                int tIndex = timeStr.indexOf("T");
                if (tIndex != -1 && timeStr.length() >= tIndex + 6) {
                    displayTime = timeStr.substring(tIndex + 1, tIndex + 6);
                }

                String condition = hour.getAsJsonObject("condition").get("text").getAsString();
                long temp = Math.round(hour.getAsJsonObject("temperature").get("value").getAsDouble());

                text1.setText(displayTime + "  |  " + temp + "°C");
                text2.setText(condition);
            } catch (Exception e) {
                text1.setText("--:--");
                text2.setText("数据解析异常");
            }

            return convertView;
        }
    }
}