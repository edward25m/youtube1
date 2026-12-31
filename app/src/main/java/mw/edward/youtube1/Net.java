package mw.edward.youtube1;

import java.io.*;
import java.net.*;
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
