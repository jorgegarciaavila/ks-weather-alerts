// SPDX-License-Identifier: MIT
package io.github.jorgegarciaavila.weatheralerts;

import java.util.*;
import java.util.concurrent.*;
import me.jxl.kiosk.plugins.KioskPlugin;
import me.jxl.kiosk.plugins.PluginHost;

/** Follows the alerts sensor, turns the alert the card shows and publishes both as data.wx. */
public final class WeatherAlerts implements KioskPlugin {
    private PluginHost host;
    private ScheduledExecutorService timer;
    private ScheduledFuture<?> turn;
    private String entity = "", status = "loading";
    private int seconds = 12, index;
    private List<Map<String, Object>> alerts = Collections.emptyList();

    @Override public synchronized void start(PluginHost host, Map<String, Object> settings) {
        this.host = host;
        timer = Executors.newSingleThreadScheduledExecutor();
        configure(settings);
    }

    @Override public synchronized void configure(Map<String, Object> settings) {
        Object s = settings.get("rotateSeconds"), e = settings.get("entity");
        seconds = s instanceof Number ? ((Number) s).intValue() : 12;
        String wanted = e == null ? "" : String.valueOf(e);
        if (!wanted.equals(entity)) {
            if (!entity.isEmpty()) host.unsubscribe("ha.entity." + entity);
            entity = wanted; alerts = Collections.emptyList(); index = 0; status = "loading";
            if (!entity.isEmpty()) host.subscribe("ha.entity." + entity);
        }
        if (entity.isEmpty()) status = "setup";
        publish(); restart();
    }

    @Override public synchronized void onEvent(String event, Map<String, Object> payload) {
        if (entity.isEmpty() || !event.equals("ks.ha.entity." + entity)) return;
        Object found = payload.get("status"), attributes = payload.get("attributes");
        status = found == null ? "available" : String.valueOf(found);
        // Through a short disconnect the last alerts stay up.
        if (status.equals("available")) {
            String shown = alerts.isEmpty() ? "" : String.valueOf(alerts.get(index).get("key"));
            int before = alerts.size();
            alerts = AlertParser.parse(attributes instanceof Map ? ((Map<?, ?>) attributes).get("alerts") : null);
            index = 0;
            for (int i = 0; i < alerts.size(); i++) if (shown.equals(alerts.get(i).get("key"))) index = i;
            if (before != alerts.size()) restart();
        }
        publish();
    }

    @Override public synchronized void execute(String command, Map<String, Object> arguments) {
        if (command.equals("next")) step(1); else if (command.equals("previous")) step(-1); else return;
        restart();
    }

    private void step(int by) {
        if (alerts.size() < 2) return;
        index = (index + by + alerts.size()) % alerts.size();
        publish();
    }

    private void restart() {
        if (turn != null) turn.cancel(false);
        turn = seconds < 1 || alerts.size() < 2 ? null : timer.scheduleWithFixedDelay(this::turn, seconds, seconds, TimeUnit.SECONDS);
    }

    private synchronized void turn() { step(1); }

    private void publish() {
        Map<String, Object> d = new HashMap<>();
        d.put("status", status); d.put("index", index); d.put("count", alerts.size()); d.put("alerts", alerts);
        try { host.publishCardData("wx", d); } catch (RuntimeException e) { host.log("Card data: " + e.getMessage()); }
    }

    @Override public synchronized void stop() { if (timer != null) timer.shutdownNow(); }
}
