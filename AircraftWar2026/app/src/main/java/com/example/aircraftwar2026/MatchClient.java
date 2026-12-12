package com.example.aircraftwar2026;

import android.os.Handler;
import android.os.Looper;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

final class MatchClient {
    interface Listener { void message(String message); }
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService writer = Executors.newSingleThreadExecutor();
    private final Listener listener;
    private volatile Socket socket;
    private volatile PrintWriter out;
    private volatile boolean closed;
    MatchClient(Listener listener) { this.listener = listener; }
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
    void send(String message) { if (!closed) try { writer.execute(() -> { PrintWriter p=out; if (p!=null && !closed) p.println(message); }); } catch (RejectedExecutionException ignored) { } }
    void close() { closed=true; main.removeCallbacksAndMessages(null); try { if(socket!=null) socket.close(); } catch(IOException ignored) { } writer.shutdownNow(); }
}
