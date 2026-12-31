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

    /** For GitHub, whose certificates come from an authority that Android 4.4 is too old to know. */
    static HttpURLConnection github(android.content.Context x, String u) throws Exception {
        InputStream i = x.getAssets().open("isrg_x1.pem"); Certificate root = CertificateFactory.getInstance("X.509").generateCertificate(i); i.close();
        KeyStore k = KeyStore.getInstance(KeyStore.getDefaultType()); k.load(null, null); k.setCertificateEntry("isrg", root);
        TrustManagerFactory t = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()); t.init(k);
        SSLContext s = SSLContext.getInstance("TLSv1.2"); s.init(null, t.getTrustManagers(), null);
        HttpsURLConnection c = (HttpsURLConnection) new URL(u).openConnection(); c.setSSLSocketFactory(new F(s.getSocketFactory()));
        c.setConnectTimeout(20000); c.setReadTimeout(30000); c.setUseCaches(false); return c;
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
