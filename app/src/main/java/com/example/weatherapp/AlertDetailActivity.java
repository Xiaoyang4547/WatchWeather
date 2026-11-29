package com.example.weatherapp;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.TextView;

public class AlertDetailActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alert_detail);
        
        // 设置深色背景
        findViewById(android.R.id.content).setBackgroundColor(Color.parseColor("#2E3A46"));

        TextView tvTitle = findViewById(R.id.tv_detail_title);
        TextView tvMeta = findViewById(R.id.tv_detail_meta);
        TextView tvDesc = findViewById(R.id.tv_detail_desc);
        TextView tvInstructionTitle = findViewById(R.id.tv_detail_instruction_title);
        TextView tvInstruction = findViewById(R.id.tv_detail_instruction);

        // 接收数据
        Intent intent = getIntent();
        String headline = intent.getStringExtra("headline");
        String sender = intent.getStringExtra("senderName");
        String issuedTime = intent.getStringExtra("issuedTime");
        String desc = intent.getStringExtra("description");
        String instruction = intent.getStringExtra("instruction");

        // 设置数据
        tvTitle.setText(headline);
        tvMeta.setText("发布机构：" + sender + "\n发布时间：" + issuedTime);
        tvDesc.setText(desc);

        // 如果有防御指南，就显示出来
        if (!TextUtils.isEmpty(instruction)) {
            tvInstructionTitle.setVisibility(android.view.View.VISIBLE);
            tvInstruction.setVisibility(android.view.View.VISIBLE);
            tvInstruction.setText(instruction);
        }
    }
}