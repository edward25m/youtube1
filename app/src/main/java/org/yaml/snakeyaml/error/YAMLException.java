package org.yaml.snakeyaml.error;

/** Stand-in: the video engine names this class, but the real library can't load on Android 4.4 and isn't used. */
public class YAMLException extends RuntimeException {
    public YAMLException(String m) { super(m); }
}
