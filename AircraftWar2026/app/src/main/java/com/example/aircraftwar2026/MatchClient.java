/*
 * MatchClient：联机 TCP 客户端
 * ├─ Listener：将服务器消息交给 GameActivity
 * ├─ connect()：在后台连接并逐行读取消息，切回主线程通知
 * ├─ send()：在单线程队列中按顺序发送消息
 * └─ close()：关闭连接、回调和发送线程
 */
package com.example.aircraftwar2026;

import android.os.Handler;
import android.os.Looper;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

/**
 * 联机 TCP 客户端：后台连接及按行接收，单线程队列发送，并将消息投递到主线程。
 * GameActivity 解析服务端消息、控制 GameView，并在页面销毁时关闭连接。
 */
final class MatchClient {
    interface Listener { void message(String message); }
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService writer = Executors.newSingleThreadExecutor();
    private final Listener listener;
    private volatile Socket socket;
    private volatile PrintWriter out;
    private volatile boolean closed;
    MatchClient(Listener listener) { this.listener = listener; }
    // 接收线程按换行读取服务端消息，再通知主线程的 GameActivity。
    void connect(String host) {
        new Thread(() -> {
            try {
                Socket s = new Socket(); socket = s;
                s.connect(new InetSocketAddress(host, 8888), 5000);
                if (closed) { s.close(); return; }
                out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);
                try (BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while (!closed && (line = in.readLine()) != null) { String value = line; main.post(() -> { if (!closed) listener.message(value); }); }
                }
                if (!closed) notifyError();
            } catch (IOException | IllegalArgumentException e) { if (!closed) notifyError(); }
        }, "match-reader").start();
    }
    private void notifyError() { main.post(() -> { if (!closed) listener.message("DISCONNECTED"); }); }
    // 单线程发送队列维持 SCORE 和 DEAD 的提交顺序。
    void send(String message) { if (!closed) try { writer.execute(() -> { PrintWriter p=out; if (p!=null && !closed) p.println(message); }); } catch (RejectedExecutionException ignored) { } }
    void close() { closed=true; main.removeCallbacksAndMessages(null); try { if(socket!=null) socket.close(); } catch(IOException ignored) { } writer.shutdownNow(); }
}
