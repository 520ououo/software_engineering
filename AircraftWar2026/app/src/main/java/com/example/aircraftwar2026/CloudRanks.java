/*
 * CloudRanks：云排行榜请求
 * ├─ upload()：联机结束后异步上传姓名和分数
 * ├─ fetch()：请求云榜并将结果交还开始页面
 * └─ request()：后台处理 HTTP POST/GET、解析响应和回调
 */
package com.example.aircraftwar2026;

import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

/**
 * 云排行榜 HTTP 客户端：联机结束时异步上传，开始页面异步查询。
 * 与 GameServer 的 /api/ranks 协议配套；请求在工作线程，查询结果回主线程。
 */
final class CloudRanks {
    interface Callback { void done(String result, boolean success); }
    static void upload(String host, String name, int score) { request(host, name, score, null); }
    static void fetch(String host, Callback callback) { request(host, null, 0, callback); }
    // POST 上传表单，GET 将服务端的 Base64 姓名和分数解码为展示文本。
    private static void request(String host, String name, int score, Callback callback) {
        new Thread(() -> {
            String text; boolean ok = false;
            HttpURLConnection c = null;
            try {
                c = (HttpURLConnection) new URL("http", host, 8080, "/api/ranks").openConnection();
                c.setConnectTimeout(5000); c.setReadTimeout(5000);
                if (name != null) {
                    c.setRequestMethod("POST"); c.setDoOutput(true);
                    c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
                    String body="name="+URLEncoder.encode(name,"UTF-8")+"&score="+score;
                    try(OutputStream out=c.getOutputStream()) { out.write(body.getBytes(StandardCharsets.UTF_8)); }
                }
                if (c.getResponseCode()!=200) throw new IOException("HTTP " + c.getResponseCode());
                StringBuilder result = new StringBuilder();
                try(BufferedReader in = new BufferedReader(new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8))) {
                    String line; int rank=1;
                    while ((line=in.readLine())!=null) {
                        if (name != null) continue;
                        String[] parts=line.split("\\t",2);
                        if(parts.length==2) result.append(rank++).append(".  ").append(new String(Base64.decode(parts[0],Base64.DEFAULT),StandardCharsets.UTF_8)).append("    ").append(parts[1]).append(" 分\n");
                    }
                }
                text=result.length()==0 ? "暂无云端成绩" : result.toString(); ok=true;
            } catch (Exception e) { text="连接失败，请检查服务地址、网络和服务端。"; }
            finally { if (c!=null) c.disconnect(); }
            if(callback!=null) { String value=text; boolean success=ok; new Handler(Looper.getMainLooper()).post(() -> callback.done(value,success)); }
        }, "cloud-ranks").start();
    }
}
