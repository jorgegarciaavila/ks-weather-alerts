package io.github.jorgegarciaavila.weatheralerts;
import java.util.*;
public class ParserTest {
    static int n;
    static void is(Object want, Object got) { n++; if (!Objects.equals(want, got)) throw new AssertionError("want <" + want + "> got <" + got + ">"); }
    static Map<String, Object> a(String event, String description) { Map<String, Object> m = new HashMap<>(); m.put("id", event); m.put("event", event); m.put("description", description); m.put("hailSize", "null"); return m; }
    @SuppressWarnings("unchecked") static List<Map<String, Object>> parts(Map<String, Object> a) { return (List<Map<String, Object>>) a.get("sections"); }
    public static void main(String[] x) {
        List<Map<String, Object>> r = AlertParser.parse(Arrays.asList(
            a("Wind Advisory", "* WHAT...South winds 25 to 35 mph with gusts up to 45 mph\nexpected.\n\n* WHERE...Portions of central Oklahoma.\n\n* IMPACTS...Tree limbs could\nbe blown down."),
            a("Severe Thunderstorm Warning", "SVROUN\n\nAt 512 PM CST, a severe thunderstorm was located near Norman,\nmoving east at 35 mph.\n\nHAZARD...60 mph wind gusts.\n\nSOURCE...Radar indicated.\n\nIMPACT...Expect damage to roofs.\n\nLocations impacted include...\nNorman, Moore and Noble."),
            a("Flood Watch", "* ADDITIONAL DETAILS...\n- At 5 PM, rain was\nfalling.\n- More rain is expected."), a("Special Weather Statement", "null")));
        is("[Severe Thunderstorm Warning, Flood Watch, Wind Advisory, Special Weather Statement]", names(r));
        is("What", parts(r.get(2)).get(0).get("title"));
        is("South winds 25 to 35 mph with gusts up to 45 mph expected.", parts(r.get(2)).get(0).get("text"));
        is("South winds 25 to 35 mph with gusts up to 45 mph expected. Tree limbs could be blown down.", r.get(2).get("summary"));
        is("60 mph wind gusts. Expect damage to roofs.", r.get(0).get("summary"));
        is("", parts(r.get(0)).get(0).get("title")); is(5, parts(r.get(0)).size());
        is("Locations impacted include... Norman, Moore and Noble.", parts(r.get(0)).get(4).get("text"));
        is("Additional details", parts(r.get(1)).get(0).get("title"));
        is("- At 5 PM, rain was falling.\n- More rain is expected.", parts(r.get(1)).get(0).get("text"));
        is(0, parts(r.get(3)).size()); is(Collections.emptyList(), r.get(0).get("tags"));
        is(0, AlertParser.parse(null).size());
        List<Object> many = new ArrayList<>(); StringBuilder big = new StringBuilder(); for (int i = 0; i < 3000; i++) big.append("word word\n\n");
        for (int i = 0; i < 30; i++) many.add(a("Flood Warning " + i, big.toString()));
        r = AlertParser.parse(many); is(12, r.size()); is(true, r.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8).length < 60000);
        System.out.println(n + " checks passed");
    }
    static String names(List<Map<String, Object>> r) { List<Object> l = new ArrayList<>(); for (Map<String, Object> m : r) l.add(m.get("event")); return l.toString(); }
}
