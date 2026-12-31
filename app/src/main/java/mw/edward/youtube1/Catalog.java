package mw.edward.youtube1;

import android.content.Context;
import android.util.Log;
import android.util.Xml;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;
import org.xmlpull.v1.XmlPullParser;

/** The rows on the home screen, filled from YouTube's public channel feeds. */
class Catalog {
    static class Video { String id, title, channel; }
    static final String[] NAMES = {"Music", "Football and sports", "News", "Movies", "Kids"};
    static final String[][] CHANNELS = {
        {"UC2pmfLm7iq6Ov1UwYrWYkZA", "UC4eYXhJI4-7wSWc8UNRwD4A", "UC2Qw1dzXDBAZPwS7zm37g8g", "UCa10nxShhzNrCE1o2ZOPztg", "UCLDAIRYteavT--GB1VtNpcg"},
        {"UCG5qGWdu8nIRZqJ_GgDwQ-w", "UC6c1z7bA__85CIWZ_jpCK-Q", "UCpcTrCXblq78GZrTUTLWeBw", "UCyGa1YEx9ST66rYrJTGIKOw", "UCWJ2lWNubArHWmf3FIHbfcQ"},
        {"UC16niRr50-MSBwiO3YDb3RA", "UCNye-wNBqNL5ZzHSJj3l8Bg", "UCknLrEdhRCp1aegoMqRaCZg", "UCoMdktPbSTixAyNGwb-UYkQ", "UC52X5wxOL_s5yw0dQk7NtgA"},
        {"UCi8e0iOVk1fEOogdfu4YgfA", "UC8IHAQMuiJdY6ALuhG7iU8Q", "UC3gNmTGu-TTbFPpfSs5kNkg"},
        {"UCbCmjCuTUZos6Inko4u57UQ", "UCAOtE1V7Ots4DjM8JLlrYgg", "UCLsooMJoIpl_7ux2jvdPB-Q", "UC5PYHgAzJ1wLEidB58SK6Xw", "UCoookXUzPciGrEZEXmh4Jjg"}
    };
    static final int PER_ROW = 16;

    static List<Video> feed(String ch) throws Exception {
        List<Video> out = new ArrayList<Video>();
        XmlPullParser x = Xml.newPullParser();
        x.setInput(new ByteArrayInputStream(Net.get("https://www.youtube.com/feeds/videos.xml?channel_id=" + ch)), null);
        Video v = null; String name = ""; boolean shorts = false;
        for (int e = x.getEventType(); e != XmlPullParser.END_DOCUMENT; e = x.next()) {
            String t = x.getName();
            if (e == XmlPullParser.START_TAG) {
                if (t.equals("entry")) { v = new Video(); shorts = false; }
                else if (v == null && t.equals("title")) name = x.nextText();
                else if (v != null && t.equals("yt:videoId")) v.id = x.nextText();
                else if (v != null && t.equals("title")) v.title = x.nextText();
                else if (v != null && t.equals("link")) { String h = x.getAttributeValue(null, "href"); shorts |= h != null && h.contains("/shorts/"); }
            } else if (e == XmlPullParser.END_TAG && t.equals("entry") && v != null) {
                v.channel = name;
                if (!shorts && v.id != null && v.title != null && !v.title.toLowerCase(Locale.US).contains("#short")) out.add(v);
                v = null;
            }
        }
        return out;
    }

    /** Mixes a row's channels together, newest first. */
    static List<Video> row(int r, ExecutorService pool) {
        List<Future<List<Video>>> f = new ArrayList<Future<List<Video>>>();
        for (final String c : CHANNELS[r]) f.add(pool.submit(new Callable<List<Video>>() { public List<Video> call() throws Exception { return feed(c); } }));
        List<List<Video>> all = new ArrayList<List<Video>>();
        for (Future<List<Video>> x : f) try { all.add(x.get()); } catch (Exception e) { Log.i("YT1", "feed failed " + e); }
        List<Video> out = new ArrayList<Video>();
        for (int i = 0; i < 15 && out.size() < PER_ROW; i++) for (List<Video> l : all) if (i < l.size() && out.size() < PER_ROW) out.add(l.get(i));
        return out;
    }

    static File file(Context c, int r) { return new File(c.getCacheDir(), "row" + r + ".json"); }
    static void save(Context c, int r, List<Video> l) {
        try { JSONArray a = new JSONArray();
            for (Video v : l) a.put(new JSONArray().put(v.id).put(v.title).put(v.channel));
            FileOutputStream o = new FileOutputStream(file(c, r)); o.write(a.toString().getBytes("UTF-8")); o.close();
        } catch (Exception e) { Log.i("YT1", "save " + e); }
    }
    static List<Video> load(Context c, int r) {
        List<Video> out = new ArrayList<Video>();
        try { RandomAccessFile f = new RandomAccessFile(file(c, r), "r"); byte[] b = new byte[(int) f.length()]; f.readFully(b); f.close();
            JSONArray a = new JSONArray(new String(b, "UTF-8"));
            for (int i = 0; i < a.length(); i++) { JSONArray j = a.getJSONArray(i); Video v = new Video(); v.id = j.getString(0); v.title = j.getString(1); v.channel = j.getString(2); out.add(v); }
        } catch (Exception e) { }
        return out;
    }
}
