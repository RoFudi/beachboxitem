package com.beachbox.item.util;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Text helpers: legacy + RGB colours, gradients, small caps and roman numerals.
 * Everything is produced as legacy strings (section sign + hex format) so it works on Spigot, Paper and Folia.
 */
public final class Text {

    private static final Pattern GRADIENT = Pattern.compile("<gradient:#([0-9a-fA-F]{6}):#([0-9a-fA-F]{6})>(.*?)</gradient>");
    private static final Pattern HEX_AMP = Pattern.compile("&#([0-9a-fA-F]{6})");
    private static final Pattern HEX_TAG = Pattern.compile("<#([0-9a-fA-F]{6})>");
    private static final String CODES = "0123456789AaBbCcDdEeFfKkLlMmNnOoRr";
    private static final String SMALL = "\u1D00\u0299\u1D04\u1D05\u1D07\uA730\u0262\u029C\u026A\u1D0A\u1D0B\u029F\u1D0D\u0274\u1D0F\u1D18\u01EB\u0280\uA731\u1D1B\u1D1C\u1D20\u1D21x\u028F\u1D22";

    private Text() {
    }

    /** Translates &amp; codes, &amp;#RRGGBB, &lt;#RRGGBB&gt; and &lt;gradient:#a:#b&gt;text&lt;/gradient&gt;. */
    public static String color(String in) {
        if (in == null || in.isEmpty()) return "";
        String s = in;

        Matcher gm = GRADIENT.matcher(s);
        StringBuilder out = new StringBuilder();
        int last = 0;
        while (gm.find()) {
            out.append(s, last, gm.start());
            out.append(gradient(stripCodes(gm.group(3)), Integer.parseInt(gm.group(1), 16), Integer.parseInt(gm.group(2), 16), false));
            last = gm.end();
        }
        out.append(s.substring(last));
        s = replaceHex(replaceHex(out.toString(), HEX_AMP), HEX_TAG);

        char[] b = s.toCharArray();
        for (int i = 0; i < b.length - 1; i++) {
            if (b[i] == '&' && CODES.indexOf(b[i + 1]) > -1) {
                b[i] = '\u00A7';
                b[i + 1] = Character.toLowerCase(b[i + 1]);
            }
        }
        return new String(b);
    }

    private static String replaceHex(String s, Pattern p) {
        Matcher m = p.matcher(s);
        StringBuilder sb = new StringBuilder();
        int last = 0;
        while (m.find()) {
            sb.append(s, last, m.start());
            sb.append(hex(Integer.parseInt(m.group(1), 16)));
            last = m.end();
        }
        sb.append(s.substring(last));
        return sb.toString();
    }

    /** Removes colour codes (&amp; and section sign variants). */
    public static String stripCodes(String s) {
        if (s == null) return "";
        return s.replaceAll("(?i)[&\u00A7][0-9A-FK-ORX]", "").replaceAll("&#[0-9a-fA-F]{6}", "");
    }

    /** Legacy hex colour: section-x followed by six section-digits. */
    public static String hex(int rgb) {
        String h = String.format("%06x", rgb & 0xFFFFFF);
        StringBuilder sb = new StringBuilder("\u00A7x");
        for (char c : h.toCharArray()) sb.append('\u00A7').append(c);
        return sb.toString();
    }

    /** Parses "#RRGGBB" / "RRGGBB"; falls back to white. */
    public static int parseHex(String s, int fallback) {
        if (s == null) return fallback;
        String h = s.startsWith("#") ? s.substring(1) : s;
        try {
            return Integer.parseInt(h, 16) & 0xFFFFFF;
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    public static String hex(String s, int fallback) {
        return hex(parseHex(s, fallback));
    }

    public static int lerp(int from, int to, double t) {
        int r = (int) Math.round(((from >> 16) & 255) + (((to >> 16) & 255) - ((from >> 16) & 255)) * t);
        int g = (int) Math.round(((from >> 8) & 255) + (((to >> 8) & 255) - ((from >> 8) & 255)) * t);
        int b = (int) Math.round((from & 255) + ((to & 255) - (from & 255)) * t);
        return (r << 16) | (g << 8) | b;
    }

    /** Per-character RGB gradient. */
    public static String gradient(String text, int from, int to, boolean bold) {
        StringBuilder sb = new StringBuilder();
        int n = text.length();
        for (int i = 0; i < n; i++) {
            char ch = text.charAt(i);
            if (ch == ' ') {
                sb.append(' ');
                continue;
            }
            double t = n <= 1 ? 0 : (double) i / (n - 1);
            sb.append(hex(lerp(from, to, t)));
            if (bold) sb.append("\u00A7l");
            sb.append(ch);
        }
        return sb.toString();
    }

    /** Converts letters to small caps while leaving colour codes and tags untouched. */
    public static String smallCaps(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length());
        int n = s.length();
        for (int i = 0; i < n; i++) {
            char c = s.charAt(i);
            if ((c == '&' || c == '\u00A7') && i + 1 < n) {
                char nx = s.charAt(i + 1);
                int len = 2;
                if (c == '&' && nx == '#' && i + 8 <= n) len = 8;
                else if (c == '\u00A7' && (nx == 'x' || nx == 'X') && i + 14 <= n) len = 14;
                sb.append(s, i, Math.min(n, i + len));
                i += len - 1;
                continue;
            }
            if (c == '<') {
                int close = s.indexOf('>', i);
                if (close > i && (s.startsWith("<gradient:", i) || s.startsWith("<#", i) || s.startsWith("</gradient", i))) {
                    sb.append(s, i, close + 1);
                    i = close;
                    continue;
                }
            }
            if (c >= 'a' && c <= 'z') sb.append(SMALL.charAt(c - 'a'));
            else if (c >= 'A' && c <= 'Z') sb.append(SMALL.charAt(c - 'A'));
            else sb.append(c);
        }
        return sb.toString();
    }

    public static String roman(int n) {
        if (n <= 0 || n > 3999) return String.valueOf(n);
        int[] v = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
        String[] r = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < v.length; i++) {
            while (n >= v[i]) {
                n -= v[i];
                sb.append(r[i]);
            }
        }
        return sb.toString();
    }

    /** "jump_boost" -> "Jump Boost". */
    public static String titleCase(String id) {
        if (id == null || id.isEmpty()) return "";
        String[] parts = id.toLowerCase(Locale.ROOT).replace('-', '_').split("[_ ]+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));
        }
        return sb.toString();
    }

    /** 10.0 -> "10", 2.5 -> "2.5", 3.14159 -> "3.14". */
    public static String num(double v) {
        if (v == Math.rint(v) && Math.abs(v) < 1e12) return String.valueOf((long) v);
        String s = String.format(Locale.ROOT, "%.4f", v);
        if (s.indexOf('.') >= 0) {
            s = s.replaceAll("0+$", "");
            if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
        }
        return s;
    }

    public static String signed(double v) {
        return (v >= 0 ? "+" : "-") + num(Math.abs(v));
    }
}
