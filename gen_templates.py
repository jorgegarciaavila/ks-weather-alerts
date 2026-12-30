"""Writes the templates of the card and the view in assets/."""
import json, os
ROOT = os.path.dirname(os.path.abspath(__file__))
WHITE, SOFT = "#FFFFFF", "rgba(255,255,255,0.78)"
MESSAGE = ("=data.wx.status == 'setup' ? 'Pick the alerts sensor in the plugin settings' : data.wx.status == 'available' ? 'No active alerts' : "
           "data.wx.status == null || data.wx.status == 'loading' ? 'Loading alerts' : 'Alerts are not available right now'")
def go(path): return {"action": "navigate", "navigation_path": path}
def text(t, size, color=WHITE, **k): return {"type": "text", "text": t, "size": size, "color": color, **k}
def col(*c, **k): return {"type": "column", "align": "stretch", "children": list(c), **k}
def row(*c, **k): return {"type": "row", "align": "center", "children": list(c), **k}
def until(a):
    return (f"({a}.ends == '' ? '' : (date({a}.ends, 'yMMMd') == date(now.iso, 'yMMMd') ? '' : date({a}.ends, 'E') + ' ') + time({a}.ends))")

# ---- Card ----
def arrow(icon, command, w, h):
    return {"type": "box", "width": w, "height": h, "align": "center", "visible": "=data.wx.count > 1", "radius": 12,
            "fill": "rgba(255,255,255,0.07)", "tap": go("ks://plugin/weather-alerts/" + command),
            "child": {"type": "icon", "icon": icon, "size": 26, "color": SOFT}}
def body(shown, w, h, icon, title, small, gap, *more):
    return row(
        arrow("mdi:chevron-left", "previous", w, h),
        {"type": "icon", "icon": "=a.icon ?? 'mdi:weather-partly-cloudy'", "size": icon, "color": "=a.accent ?? skin.muted"},
        col(text("=a.event", title, weight="semibold", max_lines="=config.wrap == true ? 2 : 1", visible="=a != null"),
            text(MESSAGE, title - 1, "skin.muted", max_lines=1, visible="=a == null"),
            text("=(data.wx.count > 1 ? (data.wx.index + 1) + '/' + data.wx.count + '  •  ' : '') + (a.ends == '' ? a.area : 'until ' + " + until("a") + " + (config.wrap == true ? '' : '  •  ' + a.area))",
                 small, "=a.accent", max_lines=1, visible="=a != null"), *more, flex=1, gap=gap),
        arrow("mdi:chevron-right", "next", w, h), gap=8, fill=True, visible=shown)
detail = text("=a.summary", 13, SOFT, max_lines="=config.lines ?? 3", line_height=1.25, visible="=a != null && a.summary != '' && (config.lines ?? 3) > 0")
card = {"type": "box", "shell": False, "radius": "=size.radius", "clip": True, "padding": "=config.compact ? 5 : 8", "align": "center",
        "let": {"a": "=data.wx.alerts[data.wx.index ?? 0]"}, "fill": "=a.tint ?? skin.card", "animate": 300,
        "tap": go("='ks://view/weather-alerts/alerts/' + (a.key ?? 'none')"),
        "child": col(body("=config.compact != true", 32, 72, 28, 16, 13, 3, detail),
                     body("=config.compact == true", 34, 40, 24, 15, 12, 0))}

# ---- View ----
pick = {"type": "box", "radius": 16, "padding": [10, 16, 10, 14], "fill": "=item.tint", "border_width": 2,
        "border": "=item.key == a.key ? item.accent : 'rgba(255,255,255,0.06)'", "opacity": "=item.key == a.key ? 1 : 0.7",
        "tap": {"action": "view-state", "vars": {"pick": "=item.key"}},
        "child": row({"type": "icon", "icon": "=item.icon", "size": 20, "color": "=item.accent"},
                     text("=item.event", 15, weight="medium", max_lines=1), gap=8)}
tag = {"type": "box", "radius": 999, "padding": [4, 12, 4, 12], "fill": "rgba(255,255,255,0.10)", "child": text("=item", 13)}
head = {"type": "box", "fill": "=a.tint", "radius": 24, "padding": 20, "child": row(
    {"type": "icon", "icon": "=a.icon", "size": 52, "color": "=a.accent"},
    col(text("=a.event", 26, weight="semibold", max_lines=2),
        text("=a.ends == '' ? '' : 'Until ' + " + until("a"), 18, "=a.accent", weight="medium", visible="=a.ends != ''"),
        text("=a.area", 15, SOFT, max_lines=3, visible="=a.area != ''"),
        {"type": "repeat", "items": "=a.tags", "direction": "wrap", "gap": 6, "template": tag, "visible": "=len(a.tags) > 0"}, flex=1, gap=6), gap=18)}
def panel(child, **k): return {"type": "box", "fill": "skin.card", "border": "skin.border", "radius": 20, "padding": 18, "child": child, **k}
part = col(text("=item.title", 14, "=a.accent", weight="semibold", visible="=item.title != ''"),
           text("=item.text", 17, "skin.text", line_height=1.35, max_lines=200), gap=3)
details = panel(col(
    text("=a.headline", 17, "skin.text", weight="semibold", max_lines=6, visible="=a.headline != ''"),
    {"type": "repeat", "items": "=a.sections", "direction": "column", "gap": 14, "template": part}, gap=14),
    visible="=a.headline != '' || len(a.sections) > 0")
todo = panel(row({"type": "icon", "icon": "mdi:shield-check-outline", "size": 26, "color": "=a.accent"},
                 col(text("What to do", 14, "=a.accent", weight="semibold"), text("=a.instruction", 17, "skin.text", line_height=1.35, max_lines=200), flex=1, gap=3),
                 gap=14, align="start"), visible="=a.instruction != ''")
view = {"type": "scroll", "direction": "vertical", "padding": [8, 24, 24, 24], "gap": 14,
        "let": {"a": "=find(data.wx.alerts, x => x.key == (state.pick ?? view.args[0])) ?? data.wx.alerts[0]"},
        "children": [
            {"type": "repeat", "items": "=data.wx.alerts", "direction": "wrap", "gap": 10, "template": pick, "visible": "=data.wx.count > 1"},
            {**head, "visible": "=a != null"},
            {**todo, "visible": "=a != null && a.instruction != ''"},
            {**details, "visible": "=a != null && (a.headline != '' || len(a.sections) > 0)"},
            text("=a.sender + (a.sent == '' ? '' : '  •  Issued ' + date(a.sent, 'E') + ' ' + time(a.sent))", 13, "skin.muted", visible="=a != null"),
            panel(row({"type": "icon", "icon": "mdi:weather-partly-cloudy", "size": 32, "color": "skin.muted"}, text(MESSAGE, 18, "skin.text", flex=1, max_lines=3), gap=14), visible="=a == null")]}
for name, t in (("cards/alerts.json", card), ("views/alerts.json", view)):
    os.makedirs(os.path.dirname(f"{ROOT}/assets/{name}"), exist_ok=True)
    json.dump(t, open(f"{ROOT}/assets/{name}", "w"), indent=1, ensure_ascii=False)
