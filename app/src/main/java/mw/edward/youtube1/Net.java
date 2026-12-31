package mw.edward.youtube1;

import java.io.*;
import java.net.*;
import java.security.KeyStore;
import java.security.cert.*;
import javax.net.ssl.*;

/** Downloads over TLS 1.2, which Android 4.4 supports but leaves switched off. */
class Net {
    static byte[] get(String u) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
        if (c instanceof HttpsURLConnection) ((HttpsURLConnection) c).setSSLSocketFactory(TLS);
        c.setConnectTimeout(20000); c.setReadTimeout(25000);
        try {
            if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
            InputStream i = c.getInputStream(); ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[16384]; int n;
            while ((n = i.read(b)) > 0) o.write(b, 0, n);
            i.close(); return o.toByteArray();
        } finally { c.disconnect(); }
    }

    interface Body { void read(InputStream in, long size) throws IOException; }

    /** For GitHub: its certificates come from an authority Android 4.4 is too old to know, so that one is included in the app. */
    static void github(android.content.Context x, String path, Body body) throws Exception {
        String host = "raw.githubusercontent.com";
        InputStream i = x.getAssets().open("isrg_x1.pem"); Certificate root = CertificateFactory.getInstance("X.509").generateCertificate(i); i.close();
        KeyStore k = KeyStore.getInstance(KeyStore.getDefaultType()); k.load(null, null); k.setCertificateEntry("isrg", root);
        TrustManagerFactory t = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()); t.init(k);
        SSLContext c = SSLContext.getInstance("TLSv1.2"); c.init(null, t.getTrustManagers(), null);
        Exception last = new IOException("no address");
        for (InetAddress ip : InetAddress.getAllByName(host)) {
            if (!(ip instanceof Inet4Address)) continue;
            Socket raw = new Socket();
            try {
                raw.connect(new InetSocketAddress(ip, 443), 15000); raw.setSoTimeout(30000);
                SSLSocket s = (SSLSocket) c.getSocketFactory().createSocket(raw, host, 443, true); s.setEnabledProtocols(new String[]{"TLSv1.2"});
                try { s.getClass().getMethod("setHostname", String.class).invoke(s, host); } catch (Exception e) { }
                s.startHandshake();
                if (!HttpsURLConnection.getDefaultHostnameVerifier().verify(host, s.getSession())) throw new SSLException("wrong certificate for " + host);
                s.getOutputStream().write(("GET " + path + " HTTP/1.1\r\nHost: " + host + "\r\nUser-Agent: YouTube1\r\nAccept-Encoding: identity\r\nConnection: close\r\n\r\n").getBytes("UTF-8"));
                InputStream in = new BufferedInputStream(s.getInputStream(), 65536);
                String line = line(in); if (!line.contains(" 200")) throw new IOException(line);
                long size = -1; while ((line = line(in)).length() > 0) if (line.toLowerCase(java.util.Locale.US).startsWith("content-length:")) size = Long.parseLong(line.substring(15).trim());
                body.read(in, size); return;
            } catch (Exception e) { last = e; } finally { try { raw.close(); } catch (IOException e) { } }
        }
        throw last;
    }
    static String line(InputStream i) throws IOException { StringBuilder b = new StringBuilder(); int c; while ((c = i.read()) >= 0 && c != '\n') if (c != '\r') b.append((char) c); return b.toString(); }

    static final SSLSocketFactory TLS = make();
    static SSLSocketFactory make() {
        try { SSLContext x = SSLContext.getInstance("TLSv1.2"); x.init(null, null, null); return new F(x.getSocketFactory()); }
        catch (Exception e) { throw new RuntimeException(e); }
    }
    static class F extends SSLSocketFactory {
        final SSLSocketFactory d; F(SSLSocketFactory d) { this.d = d; }
        Socket on(Socket s) { if (s instanceof SSLSocket) ((SSLSocket) s).setEnabledProtocols(new String[]{"TLSv1.2"}); return s; }
        public String[] getDefaultCipherSuites() { return d.getDefaultCipherSuites(); }
        public String[] getSupportedCipherSuites() { return d.getSupportedCipherSuites(); }
        public Socket createSocket() throws IOException { return on(d.createSocket()); }
        public Socket createSocket(Socket s, String a, int p, boolean c) throws IOException { return on(d.createSocket(s, a, p, c)); }
        public Socket createSocket(String a, int p) throws IOException { return on(d.createSocket(a, p)); }
        public Socket createSocket(String a, int p, InetAddress l, int q) throws IOException { return on(d.createSocket(a, p, l, q)); }
        public Socket createSocket(InetAddress a, int p) throws IOException { return on(d.createSocket(a, p)); }
        public Socket createSocket(InetAddress a, int p, InetAddress l, int q) throws IOException { return on(d.createSocket(a, p, l, q)); }
    }
}
