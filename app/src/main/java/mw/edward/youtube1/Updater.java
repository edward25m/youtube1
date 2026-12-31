package mw.edward.youtube1;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;
import java.io.*;
import java.net.HttpURLConnection;
import java.security.*;
import org.json.JSONObject;

/** Finds new versions in the app's own GitHub repo. Android only accepts one signed with the same key. */
class Updater {
    interface Progress { void at(int percent); }
    static final String BASE = "https://raw.githubusercontent.com/edward25m/youtube1/release/";

    /** Returns the newer version's details, or null. */
    static JSONObject check(Activity a) {
        try {
            HttpURLConnection c = Net.github(a, BASE + "update.json?t=" + System.currentTimeMillis() / 60000);
            try {
                if (c.getResponseCode() != 200) { Log.i("YT1", "update check HTTP " + c.getResponseCode()); return null; }
                ByteArrayOutputStream o = new ByteArrayOutputStream(); copy(c.getInputStream(), o, null, 0, null);
                JSONObject j = new JSONObject(o.toString("UTF-8")); int mine = a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionCode;
                Log.i("YT1", "update check: have " + mine + ", newest " + j.getInt("code"));
                return j.getInt("code") > mine ? j : null;
            } finally { c.disconnect(); }
        } catch (Throwable e) { Log.i("YT1", "update check failed " + e); return null; }
    }

    static void copy(InputStream i, OutputStream o, MessageDigest d, long size, Progress p) throws IOException {
        byte[] b = new byte[32768]; int n, last = -1; long t = 0;
        while ((n = i.read(b)) > 0) { o.write(b, 0, n); if (d != null) d.update(b, 0, n); t += n; if (p != null) { int q = (int) (t * 100 / size); if (q != last) p.at(last = q); } }
        i.close();
    }

    /** Downloads the update, checks it is complete, then opens Android's own install screen. */
    static void install(final Activity a, JSONObject j, Progress p) throws Exception {
        final File f = new File(a.getFilesDir(), "update.apk");
        MessageDigest d = MessageDigest.getInstance("SHA-256");
        HttpURLConnection c = Net.github(a, BASE + "YouTube1.apk?v=" + j.getInt("code"));
        try {
            if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
            FileOutputStream o = new FileOutputStream(f); try { copy(c.getInputStream(), o, d, j.getLong("size"), p); } finally { o.close(); }
        } finally { c.disconnect(); }
        StringBuilder s = new StringBuilder(); for (byte b : d.digest()) s.append(String.format("%02x", b));
        if (!s.toString().equals(j.getString("sha256"))) { f.delete(); throw new IOException("incomplete download"); }
        f.setReadable(true, false); a.getFilesDir().setExecutable(true, false);
        Log.i("YT1", "update downloaded");
        a.runOnUiThread(new Runnable() { public void run() {
            a.startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(Uri.fromFile(f), "application/vnd.android.package-archive").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } });
    }
}
