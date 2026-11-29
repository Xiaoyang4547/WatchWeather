package com.example.weatherapp;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class SearchActivity extends Activity {

    private EditText etSearch;
    private ListView lvResults;
    private List<String> displayList = new ArrayList<>();
    private List<JsonObject> resultList = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        etSearch = findViewById(R.id.et_search);
        Button btnSearch = findViewById(R.id.btn_search);
        lvResults = findViewById(R.id.lv_results);

        // 适配深色背景的简单列表
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, displayList);
        lvResults.setAdapter(adapter);

        btnSearch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String keyword = etSearch.getText().toString().trim();
                if (!keyword.isEmpty()) {
                    searchCity(keyword);
                }
            }
        });

        // 点击列表项，保存并返回
        lvResults.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                JsonObject selected = resultList.get(position);
                String name = selected.get("name").getAsString();
                String lat = selected.get("lat").getAsString();
                String lon = selected.get("lon").getAsString();

                // 保存到 SharedPreferences
                SharedPreferences sp = getSharedPreferences("WeatherApp", Context.MODE_PRIVATE);
                sp.edit()
                  .putString("city_name", name)
                  .putString("city_lat", lat)
                  .putString("city_lon", lon)
                  .apply();

                Toast.makeText(SearchActivity.this, "已保存: " + name, Toast.LENGTH_SHORT).show();
                finish(); // 关闭当前页面，回到主页
            }
        });
    }

    private void searchCity(String keyword) {
        displayList.clear();
        resultList.clear();
        adapter.notifyDataSetChanged();
        Toast.makeText(this, "搜索中...", Toast.LENGTH_SHORT).show();

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    // 关键：对用户输入的城市名进行 URL 编码（处理中文和特殊字符）
                    String encodedKeyword = URLEncoder.encode(keyword, "UTF-8");
                    String url = "https://" + MainActivity.API_HOST + "/geo/v2/city/lookup?location=" + encodedKeyword;
                    
                    Request request = new Request.Builder()
                            .url(url)
                            .addHeader("X-QW-Api-Key", MainActivity.API_KEY)
                            .build();

                    // 复用 MainActivity 的 TLS 配置
                    OkHttpClient client = new OkHttpClient.Builder()
                            .sslSocketFactory(MainActivity.getCompatSSLSocketFactory(), MainActivity.getTrustManager())
                            .build();
                            
                    Response response = client.newCall(request).execute();
                    if (response.isSuccessful() && response.body() != null) {
                        String json = response.body().string();
                        JsonObject root = new JsonParser().parse(json).getAsJsonObject();
                        String code = root.has("code") ? root.get("code").getAsString() : "";
                        JsonArray locations = root.getAsJsonArray("location");

                        if ("200".equals(code) && locations != null) {
                            for (int i = 0; i < locations.size(); i++) {
                                JsonObject loc = locations.get(i).getAsJsonObject();
                                String name = loc.get("name").getAsString();
                                String adm2 = loc.get("adm2").getAsString(); // 上级行政区
                                resultList.add(loc);
                                displayList.add(name + " - " + adm2);
                            }
                        }

                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                adapter.notifyDataSetChanged();
                                if (displayList.isEmpty()) {
                                    Toast.makeText(SearchActivity.this, "未找到该城市", Toast.LENGTH_SHORT).show();
                                }
                            }
                        });
                    }
                } catch (Exception e) {
                    Log.e("WeatherApp", "Search error", e);
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            Toast.makeText(SearchActivity.this, "搜索异常，请重试", Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            }
        }).start();
    }
}
