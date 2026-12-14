/*
 * GameServer：独立局域网服务端
 * ├─ main()：启动 HTTP 云榜与 TCP 监听，连接两人组成房间
 * ├─ Room.message()/disconnect()：转发分数、双方结束后结算及断线通知
 * ├─ Peer.run()/send()：逐行接收与发送每位玩家的 TCP 消息
 * └─ ranks()：接收成绩上传、读写 ranks.tsv 并返回排序结果
 */
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * 独立局域网服务端：TCP 8888 负责双人配对和分数同步，HTTP 8080 负责云榜。
 * 对应 Android 端 MatchClient 和 CloudRanks；两条通信链路和本地 SQLite 分开。
 */
public class GameServer {
    private static final ExecutorService workers = Executors.newCachedThreadPool();
    private static final Object matchmaking = new Object();
    private static final Object rankLock = new Object();
    private static final Path rankFile = Paths.get("ranks.tsv");
    private static Peer waiting;

    // 同时启动 HTTP 榜单和 TCP 监听；每两名连接组成一个房间。
    public static void main(String[] args) throws Exception {
        HttpServer http = HttpServer.create(new InetSocketAddress(8080), 0);
        http.createContext("/api/ranks", GameServer::ranks);
        http.setExecutor(workers); http.start();
        try (ServerSocket server = new ServerSocket(8888)) {
            System.out.println("TCP 8888; HTTP 8080. Press Ctrl+C to stop.");
            while (true) {
                Peer peer = new Peer(server.accept());
                synchronized (matchmaking) {
                    if (waiting == null) { waiting = peer; peer.send("WAIT"); }
                    else {
                        Peer first = waiting; waiting = null;
                        Room room = new Room(first, peer); first.room = room; peer.room = room;
                        first.send("START"); peer.send("START");
                    }
                }
                workers.execute(peer);
            }
        }
    }
    // 房间串行处理双方分数和死亡状态，双方结束后分别返回己方/对方分数。
    private static final class Room {
        final Peer a,b; int scoreA, scoreB; boolean deadA, deadB, closed;
        Room(Peer a, Peer b) { this.a=a; this.b=b; }
        synchronized void message(Peer from, String line) {
            if (closed) return;
            String[] p = line.split(" ");
            if (p.length != 2 || !(p[0].equals("SCORE") || p[0].equals("DEAD"))) return;
            int score; try { score = Integer.parseInt(p[1]); } catch (NumberFormatException e) { return; }
            if (score < 0 || score > 10000000 || (from == a ? deadA : deadB)) return;
            if (from == a) scoreA=score; else scoreB=score;
            Peer other = from == a ? b : a;
            other.send("OPPONENT " + score);
            if (p[0].equals("DEAD")) {
                if (from == a) deadA=true; else deadB=true;
                other.send("OPPONENT_DEAD " + score);
                if (deadA && deadB) {
                    a.send("RESULT " + scoreA + " " + scoreB);
                    b.send("RESULT " + scoreB + " " + scoreA);
                    closed=true;
                }
            }
        }
        synchronized void disconnect(Peer from) {
            if (!closed) { closed=true; (from == a ? b : a).send("DISCONNECTED"); }
        }
    }
    // 每个连接独立读取按行分帧的消息，断线时通知房间或移出等待队列。
    private static final class Peer implements Runnable {
        final Socket socket; final BufferedReader input; final PrintWriter output;
        volatile Room room;
        Peer(Socket socket) throws IOException {
            this.socket=socket;
            input=new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            output=new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        }
        synchronized void send(String s) { output.println(s); }
        public void run() {
            try { String line; while ((line=input.readLine()) != null) { if (line.length()>128) break; if (room!=null) room.message(this,line); } }
            catch (IOException ignored) { }
            finally {
                synchronized (matchmaking) { if (waiting==this) waiting=null; }
                if (room!=null) room.disconnect(this);
                try { socket.close(); } catch (IOException ignored) { }
            }
        }
    }
    // 云榜使用 HTTP 表单上传、文本查询，成绩存到服务端工作目录 ranks.tsv。
    private static void ranks(HttpExchange exchange) throws IOException {
        int status=200; String response;
        try {
            if (exchange.getRequestMethod().equals("POST")) {
                byte[] body=exchange.getRequestBody().readNBytes(4097);
                if (body.length>4096) throw new IllegalArgumentException();
                Map<String,String> params=new HashMap<>();
                for (String part : new String(body, StandardCharsets.UTF_8).split("&")) {
                    String[] kv=part.split("=",2);
                    if (kv.length==2) params.put(URLDecoder.decode(kv[0], "UTF-8"), URLDecoder.decode(kv[1], "UTF-8"));
                }
                String name=params.getOrDefault("name", "").trim(); int score=Integer.parseInt(params.getOrDefault("score", "-1"));
                if (name.isEmpty() || name.length()>20 || score<0 || score>10000000) throw new IllegalArgumentException();
                String encoded=Base64.getEncoder().encodeToString(name.getBytes(StandardCharsets.UTF_8));
                synchronized(rankLock) { Files.writeString(rankFile, encoded+"\t"+score+"\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND); }
                response="OK";
            } else if (exchange.getRequestMethod().equals("GET")) {
                List<String[]> rows=new ArrayList<>();
                synchronized(rankLock) { if (Files.exists(rankFile)) for(String line:Files.readAllLines(rankFile,StandardCharsets.UTF_8)) { String[] parts=line.split("\\t"); if(parts.length==2) try { Integer.parseInt(parts[1]); Base64.getDecoder().decode(parts[0]); rows.add(parts); } catch(IllegalArgumentException ignored) {} } }
                rows.sort((a,b)->Integer.compare(Integer.parseInt(b[1]),Integer.parseInt(a[1])));
                StringBuilder result=new StringBuilder(); for(int i=0;i<Math.min(rows.size(),50);i++) result.append(rows.get(i)[0]).append('\t').append(rows.get(i)[1]).append('\n');
                response=result.toString();
            } else { status=405; response="Method not allowed"; }
        } catch (IllegalArgumentException e) { status=400; response="Invalid input"; }
        catch (IOException e) { status=500; response="Storage error"; }
        byte[] bytes=response.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type","text/plain; charset=utf-8");
        exchange.sendResponseHeaders(status,bytes.length); try(OutputStream out=exchange.getResponseBody()) { out.write(bytes); }
    }
}
