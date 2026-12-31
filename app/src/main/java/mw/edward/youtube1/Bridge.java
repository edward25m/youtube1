package mw.edward.youtube1;

import java.io.*;
import java.net.*;
import java.util.concurrent.*;

/** Serves the player page to this TV only, and passes messages between it and the app. */
class Bridge {
    interface Listener { void event(String s); }
    final ServerSocket server; final byte[] page; final Listener l;
    final LinkedBlockingQueue<String> cmds = new LinkedBlockingQueue<String>();

    Bridge(byte[] page, Listener l) throws IOException {
        this.page = page; this.l = l;
        server = new ServerSocket(0, 20, InetAddress.getByName("127.0.0.1"));
        Thread t = new Thread() { public void run() { loop(); } }; t.setDaemon(true); t.start();
    }
    String url() { return "http://127.0.0.1:" + server.getLocalPort() + "/"; }
    void send(String c) { cmds.offer(c); }
    void close() { try { server.close(); } catch (IOException e) { } }

    void loop() {
        while (!server.isClosed()) {
            try {
                final Socket s = server.accept();
                Thread t = new Thread() { public void run() { try { serve(s); } catch (Throwable e) { } finally { try { s.close(); } catch (IOException e) { } } } };
                t.setDaemon(true); t.start();
            } catch (IOException e) { }
        }
    }

    void serve(Socket s) throws Exception {
        s.setSoTimeout(10000);
        BufferedReader r = new BufferedReader(new InputStreamReader(s.getInputStream(), "UTF-8"));
        String q = r.readLine(); if (q == null) return;
        String h; while ((h = r.readLine()) != null && h.length() > 0) { }
        String path = q.split(" ")[1]; byte[] b = new byte[0]; String type = "text/plain", code = "200 OK";
        if (path.equals("/")) { b = page; type = "text/html; charset=utf-8"; cmds.clear(); }
        else if (path.startsWith("/ev?")) l.event(URLDecoder.decode(path.substring(4), "UTF-8"));
        else if (path.equals("/cmd")) { String c = cmds.poll(20, TimeUnit.SECONDS); if (c != null) b = c.getBytes("UTF-8"); }
        else code = "404 Not Found";
        OutputStream o = s.getOutputStream();
        o.write(("HTTP/1.1 " + code + "\r\nContent-Type: " + type + "\r\nContent-Length: " + b.length + "\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n").getBytes("UTF-8"));
        o.write(b); o.flush();
    }
}
