// SPDX-License-Identifier: MIT
package io.github.jorgegarciaavila.weatheralerts;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns the alerts of the Weather Alerts integration into what the templates draw. No Android here, so it runs in a plain test. */
final class AlertParser {
    static final int MAX_ALERTS = 12, MAX_SECTIONS = 20, MAX_TEXT = 3900;
    /** All alerts together stay well under the 64 KB a plugin may publish. */
    static final int BUDGET = 40000;
    /** A labelled paragraph: "* WHAT...", "HAZARD..." or "WIND...". */
    private static final Pattern LABEL = Pattern.compile("^(?:\\*\\s*)?([A-Z][A-Z0-9 /&'-]{2,40}?)\\.\\.\\.\\s*(.*)$", Pattern.DOTALL);
    private static final List<String> LEVELS = Arrays.asList("warning", "watch", "advisory", "other");

    private AlertParser() { }

    static List<Map<String, Object>> parse(Object source) {
        List<Map<String, Object>> alerts = new ArrayList<>();
        if (!(source instanceof List)) return alerts;
        List<?> list = (List<?>) source;
        int budget = BUDGET / Math.max(1, Math.min(MAX_ALERTS, list.size()));
        for (Object o : list) if (o instanceof Map) alerts.add(alert((Map<?, ?>) o, budget));
        // The most serious first. The sort is stable, so the sensor's order holds within a level.
        Collections.sort(alerts, (a, b) -> LEVELS.indexOf(a.get("level")) - LEVELS.indexOf(b.get("level")));
        return alerts.size() > MAX_ALERTS ? new ArrayList<>(alerts.subList(0, MAX_ALERTS)) : alerts;
    }

    private static Map<String, Object> alert(Map<?, ?> a, int budget) {
        Map<String, Object> r = new HashMap<>();
        String event = first(text(a, "event"), text(a, "title"), "Weather alert"), level = level(event);
        r.put("key", Integer.toHexString((text(a, "id") + event + text(a, "sent")).hashCode()));
        r.put("event", cut(event, 200)); r.put("level", level);
        r.put("tint", level.equals("warning") ? "#451F23" : level.equals("watch") ? "#41311D" : level.equals("advisory") ? "#332F21" : "#1A2028");
        r.put("accent", level.equals("warning") ? "#E58A93" : level.equals("watch") ? "#E8B26A" : level.equals("advisory") ? "#D9CB82" : "#9FB4C7");
        r.put("icon", first(text(a, "icon"), "mdi:alert"));
        r.put("area", cut(text(a, "area"), 600));
        r.put("ends", first(text(a, "endsExpires"), text(a, "ends"), text(a, "expires")));
        r.put("sent", text(a, "sent")); r.put("sender", cut(text(a, "senderName"), 120));
        r.put("headline", cut(text(a, "NWSheadline").replaceAll("\\.\\.\\.\\s*\\.\\.\\.", "  •  "), 400));
        List<String> tags = new ArrayList<>();
        for (String k : new String[]{"severity", "urgency", "certainty"}) { String v = text(a, k); if (!v.isEmpty() && !v.equals("Unknown")) tags.add(v); }
        for (String[] k : new String[][]{{"windGust", "Wind "}, {"hailSize", "Hail "}}) { String v = text(a, k[0]); if (!v.isEmpty()) tags.add(cut(k[1] + v, 40)); }
        r.put("tags", tags);
        List<Map<String, Object>> sections = sections(text(a, "description"), budget * 3 / 4);
        r.put("sections", sections);
        r.put("summary", summary(sections));
        r.put("instruction", cut(join(sections(text(a, "instruction"), budget / 4)), MAX_TEXT));
        return r;
    }

    static String level(String event) {
        String e = event.toLowerCase(Locale.ROOT);
        return e.contains("warning") || e.contains("emergency") ? "warning" : e.contains("watch") ? "watch" : e.contains("advisory") ? "advisory" : "other";
    }

    static List<Map<String, Object>> sections(String text, int budget) {
        List<Map<String, Object>> r = new ArrayList<>();
        for (String paragraph : paragraphs(text)) {
            // The product code some offices leave at the top, such as SVROUN.
            if (r.isEmpty() && paragraph.matches("[A-Z0-9]{5,8}")) continue;
            Matcher m = LABEL.matcher(paragraph);
            String title = "", body = paragraph;
            if (m.matches()) { title = m.group(1).trim(); title = title.charAt(0) + title.substring(1).toLowerCase(Locale.ROOT); body = m.group(2).trim(); }
            else if (body.startsWith("* ")) body = body.substring(2);
            if (body.isEmpty() && title.isEmpty()) continue;
            body = cut(body, Math.min(MAX_TEXT, budget));
            budget -= body.length();
            Map<String, Object> s = new HashMap<>();
            s.put("title", title); s.put("text", body);
            r.add(s);
            if (r.size() == MAX_SECTIONS || budget < 80) break;
        }
        return r;
    }

    /** Undoes the fixed line width of the Weather Service, and keeps list items and tables on lines of their own. */
    private static List<String> paragraphs(String text) {
        List<String> r = new ArrayList<>();
        StringBuilder now = new StringBuilder();
        boolean table = false;
        for (String raw : text.replace("\r", "").split("\n")) {
            String line = raw.trim();
            boolean starts = line.startsWith("* ") || line.matches("^[A-Z][A-Z /&'-]{2,30}\\.\\.\\.\\S.*");
            if (line.isEmpty() || starts) { if (now.length() > 0) r.add(now.toString()); now.setLength(0); table = false; }
            if (line.isEmpty()) continue;
            boolean columns = line.matches(".*\\S {3,}\\S.*");
            if (now.length() > 0) now.append(line.startsWith("- ") || columns || table ? '\n' : ' ');
            now.append(line);
            table = columns;
        }
        if (now.length() > 0) r.add(now.toString());
        return r;
    }

    /** What is coming and what it does, for the card. */
    private static String summary(List<Map<String, Object>> sections) {
        String what = "", impact = "", any = "";
        for (Map<String, Object> s : sections) {
            String title = String.valueOf(s.get("title")), text = String.valueOf(s.get("text"));
            if (any.isEmpty()) any = text;
            if (what.isEmpty() && (title.equals("What") || title.equals("Hazard"))) what = text;
            if (impact.isEmpty() && title.startsWith("Impact")) impact = text;
        }
        return cut((what.isEmpty() ? any : (what + " " + impact).trim()).replace('\n', ' '), 600);
    }

    private static String join(List<Map<String, Object>> sections) {
        StringBuilder b = new StringBuilder();
        for (Map<String, Object> s : sections) {
            if (b.length() > 0) b.append("\n\n");
            if (!"".equals(s.get("title"))) b.append(s.get("title")).append(": ");
            b.append(s.get("text"));
        }
        return b.toString();
    }

    /** The integration writes a missing value as the text "null". */
    private static String text(Map<?, ?> a, String key) {
        Object o = a.get(key);
        String s = o == null ? "" : String.valueOf(o).trim();
        return s.equals("null") || s.equals("None") ? "" : s;
    }
    private static String first(String... all) { for (String s : all) if (!s.isEmpty()) return s; return ""; }
    private static String cut(String s, int max) { return s.length() <= max ? s : s.substring(0, Math.max(0, max - 1)).trim() + "…"; }
}
