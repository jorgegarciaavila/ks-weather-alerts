# Weather Alerts for Kiosk Satellite

National Weather Service alerts for native dashboards in [Kiosk Satellite](https://github.com/jxlarrea/kiosk-satellite): a card that shows one alert at a time, and a full-screen view with the whole alert. Both are drawn by the app, so nothing loads a web page.

## Features

- **Card:** name, end time, area and what to expect. With several alerts it has arrows and a counter, and turns by itself
- **Full view:** a tap on the card opens the alert with What, Where, When and Impacts, plus what to do. Buttons on top switch between alerts
- Colors by type: wine for warnings, brown for watches, olive for advisories
- The most serious alert comes first

## Requirements

- Kiosk Satellite 2026.12.37 or newer
- The [Weather Alerts](https://github.com/custom-components/weatheralerts) integration in Home Assistant, a version whose sensor has an `alerts` attribute

## Installation

1. Download the ZIP from this repository's latest release, or build it (below).
2. In Kiosk Satellite open **Plugin Manager > Developer Tools > Install from ZIP**, pick the file and enable the plugin.
3. In the plugin's settings pick the **Alerts sensor**.
4. Add the **Weather Alerts** card to a native dashboard. It works best 12 columns wide and 2 rows tall. For a slim version turn on **One row** and set its size to 1 row.
5. To hide the card when there are no alerts, set its **Visibility** to the sensor being above 0.

The view does not show up in Quick Controls. Its link is `ks://view/weather-alerts/alerts`.

## Settings

| Setting | Where | What it does |
| --- | --- | --- |
| Alerts sensor | Plugin | The sensor to follow |
| Seconds per alert | Plugin | How fast the card turns. 0 turns it off |
| One row | Card | Only the name, counter, end time and area |
| Lines of detail | Card | How much text the card shows |

## Build

Needs Python 3, JDK 17 or newer and an Android SDK with build-tools.

```sh
python3 gen_templates.py    # only after changing the layout
ANDROID_HOME=~/Android/Sdk python3 tools/build.py
```

The ZIP lands in `dist/`. The parser has a plain Java test:

```sh
javac -d /tmp/wx src/io/github/jorgegarciaavila/weatheralerts/AlertParser.java test/ParserTest.java
java -cp /tmp/wx io.github.jorgegarciaavila.weatheralerts.ParserTest
```

## License

[MIT](LICENSE). `sdk/` and `tools/` come from the Kiosk Satellite plugin SDK (Apache 2.0). See [NOTICE](NOTICE). Not affiliated with the National Weather Service, and not a replacement for a weather radio or phone alerts.
