package mw.edward.youtube1;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;
import java.io.*;
import java.security.*;
import org.json.JSONObject;

/**
 * Installs new versions from the app's own GitHub repo. The video engine downloads them, because Android 4.4 itself
 * is too old to connect to GitHub. Android only accepts an update signed with the same key as this app.
 */
class Updater {
    static File file(Activity a) { return new File(a.getFilesDir(), "update.apk"); }

    static void add(Activity a, int part, byte[] b) throws IOException {
        FileOutputStream o = new FileOutputStream(file(a), part > 0); try { o.write(b); } finally { o.close(); }
    }

    /** Checks the download is complete, then opens Android's own install screen. */
    static void install(final Activity a, JSONObject j) throws Exception {
        final File f = file(a); MessageDigest d = MessageDigest.getInstance("SHA-256");
        FileInputStream i = new FileInputStream(f); byte[] b = new byte[65536]; int n;
        while ((n = i.read(b)) > 0) d.update(b, 0, n);
        i.close(); StringBuilder s = new StringBuilder(); for (byte x : d.digest()) s.append(String.format("%02x", x));
        if (!s.toString().equals(j.getString("sha256"))) { f.delete(); throw new IOException("incomplete download"); }
        f.setReadable(true, false); a.getFilesDir().setExecutable(true, false);
        Log.i("YT1", "update downloaded");
        a.runOnUiThread(new Runnable() { public void run() {
            a.startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(Uri.fromFile(f), "application/vnd.android.package-archive").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } });
    }
}
