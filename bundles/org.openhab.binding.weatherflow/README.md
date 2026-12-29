# WeatherFlow Binding

This binding receives the measurements of [WeatherFlow Tempest](https://tempest.earth/) weather stations.
The hub of the station broadcasts them on the local network, so they arrive without the cloud, an account or a token.
The forecast is optional and comes from the WeatherFlow cloud.

The binding is based on the WeatherFlow SmartWeather binding by William Welliver.

## Supported Things

| Type   | Thing Type | Description                                                  |
|--------|------------|--------------------------------------------------------------|
| Bridge | `hub`      | Hub that connects weather stations to the network            |
| Thing  | `tempest`  | Tempest weather station, connected to a hub                  |
| Thing  | `forecast` | Current conditions and forecast of a station, from the cloud |

The older Air and Sky sensors are not supported.

## Discovery

The hub appears in the Inbox shortly after the binding is installed.
The Tempest appears after its hub has been added.
The forecast must be added manually, because it needs an access token.

The hub sends its messages to UDP port 50222 on the local network:

- The openHAB server must be on the same network as the hub, because routers do not forward broadcasts.
- If the openHAB server has a firewall, allow incoming UDP messages on port 50222.
- If openHAB runs in Docker, use host networking.

## Thing Configuration

### `hub`

| Parameter      | Type | Required | Default | Description                                     |
|----------------|------|----------|---------|-------------------------------------------------|
| `serialNumber` | text | yes      |         | Serial number of the hub, such as `HB-00012345` |

### `tempest`

| Parameter      | Type    | Required | Default | Description                                                                      |
|----------------|---------|----------|---------|----------------------------------------------------------------------------------|
| `serialNumber` | text    | yes      |         | Serial number of the Tempest, such as `ST-00012345`                              |
| `elevation`    | decimal | no       |         | Height of the Tempest above sea level in meters, needed for `sea-level-pressure` |

### `forecast`

| Parameter         | Type    | Required | Default | Description                                                                    |
|-------------------|---------|----------|---------|--------------------------------------------------------------------------------|
| `stationId`       | integer | yes      |         | Number of the station, shown on tempestwx.com under Settings, Stations, Status |
| `token`           | text    | yes      |         | Personal access token                                                          |
| `refreshInterval` | integer | no       | 15      | Time between requests in minutes, at least 5. Advanced.                        |

To create a token, sign in to [tempestwx.com](https://tempestwx.com) and open Settings, Data Authorizations, Create Token.
WeatherFlow allows owners to use the data of their own stations for [personal use](https://weatherflow.github.io/Tempest/api/remote-developer-policy.html).

## Channels

All channels are read-only.

### `hub`

| Channel  | Item Type    | Description                             |
|----------|--------------|-----------------------------------------|
| `rssi`   | Number:Power | Strength of the Wi-Fi signal. Advanced. |
| `uptime` | Number:Time  | Time since the last restart. Advanced.  |

### `tempest`

The Tempest reports its measurements every minute, and less often when its battery is low.

| Channel                | Item Type                | Description                                                        |
|------------------------|--------------------------|--------------------------------------------------------------------|
| `observation-time`     | DateTime                 | Time of the measurements                                           |
| `temperature`          | Number:Temperature       | Air temperature                                                    |
| `humidity`             | Number:Dimensionless     | Relative humidity                                                  |
| `pressure`             | Number:Pressure          | Air pressure at the station, not adjusted to sea level             |
| `sea-level-pressure`   | Number:Pressure          | Air pressure adjusted to sea level, needs the `elevation`          |
| `feels-like`           | Number:Temperature       | Temperature as it feels, with wind and humidity taken into account |
| `dew-point`            | Number:Temperature       | Dew point temperature                                              |
| `wet-bulb-temperature` | Number:Temperature       | Wet bulb temperature. Advanced.                                    |
| `wind-speed`           | Number:Speed             | Average wind speed                                                 |
| `wind-gust`            | Number:Speed             | Highest wind speed                                                 |
| `wind-lull`            | Number:Speed             | Lowest wind speed                                                  |
| `wind-direction`       | Number:Angle             | Direction that the wind comes from                                 |
| `rapid-wind-speed`     | Number:Speed             | Current wind speed, updated every few seconds. Advanced.           |
| `rapid-wind-direction` | Number:Angle             | Current wind direction, updated every few seconds. Advanced.       |
| `illuminance`          | Number:Illuminance       | Brightness of the daylight                                         |
| `uv-index`             | Number                   | Ultraviolet index                                                  |
| `solar-radiation`      | Number:Intensity         | Power of the sunlight per area                                     |
| `precipitation`        | Number:Length            | Amount of precipitation since the previous report                  |
| `precipitation-rate`   | Number:Speed             | Precipitation per hour, calculated from the last report            |
| `precipitation-type`   | String                   | `NONE`, `RAIN`, `HAIL` or `RAIN_HAIL`                              |
| `lightning-count`      | Number                   | Number of lightning strikes since the previous report              |
| `lightning-distance`   | Number:Length            | Average distance of these strikes                                  |
| `last-strike-time`     | DateTime                 | Time of the last lightning strike                                  |
| `last-strike-distance` | Number:Length            | Distance of the last lightning strike                              |
| `last-strike-energy`   | Number                   | Energy of the last lightning strike, without unit. Advanced.       |
| `sensor-status`        | String                   | `OK`, or the problems that the Tempest reports                     |
| `battery-voltage`      | Number:ElectricPotential | Voltage of the battery. Advanced.                                  |
| `report-interval`      | Number:Time              | Time between reports. Advanced.                                    |
| `wind-sample-interval` | Number:Time              | Time between wind measurements. Advanced.                          |
| `rssi`                 | Number:Power             | Signal strength of the Tempest at the hub. Advanced.               |
| `hub-rssi`             | Number:Power             | Signal strength of the hub at the Tempest. Advanced.               |
| `uptime`               | Number:Time              | Time since the last restart. Advanced.                             |

The binding calculates `sea-level-pressure`, `feels-like`, `dew-point`, `wet-bulb-temperature` and `precipitation-rate` with the [formulas of WeatherFlow](https://weatherflow.github.io/Tempest/api/derived-metric-formulas.html).

To keep the event log short, `rssi`, `hub-rssi`, `uptime` and `battery-voltage` are updated every 15 minutes.
The firmware version is a property of the Thing.

The Tempest does not detect snow.

These channels trigger rules:

| Trigger Channel       | Description                                                                            |
|-----------------------|----------------------------------------------------------------------------------------|
| `lightning-strike`    | The Tempest detected a lightning strike. The `last-strike` channels are updated first. |
| `precipitation-start` | Precipitation has started                                                              |

### `forecast`

The channel group `station` describes the station:

| Channel        | Item Type | Description                                                                   |
|----------------|-----------|-------------------------------------------------------------------------------|
| `station#name` | String    | Name of the station                                                           |
| `station#json` | String    | Complete answer of the cloud in JSON format, for widgets and rules. Advanced. |

The channel group `current` contains the current conditions:

| Channel                              | Item Type            | Description                                              |
|--------------------------------------|----------------------|----------------------------------------------------------|
| `current#observation-time`           | DateTime             | Time of the measurements                                 |
| `current#conditions`                 | String               | Description of the weather                               |
| `current#icon`                       | String               | Name of the weather icon, such as `clear-day`. Advanced. |
| `current#temperature`                | Number:Temperature   | Air temperature                                          |
| `current#feels-like`                 | Number:Temperature   | Temperature as it feels                                  |
| `current#dew-point`                  | Number:Temperature   | Dew point temperature                                    |
| `current#wet-bulb-temperature`       | Number:Temperature   | Wet bulb temperature. Advanced.                          |
| `current#wet-bulb-globe-temperature` | Number:Temperature   | Measure of the heat stress in direct sunlight. Advanced. |
| `current#humidity`                   | Number:Dimensionless | Relative humidity                                        |
| `current#pressure`                   | Number:Pressure      | Air pressure at the station                              |
| `current#sea-level-pressure`         | Number:Pressure      | Air pressure adjusted to sea level                       |
| `current#pressure-trend`             | String               | `falling`, `steady` or `rising`                          |
| `current#wind-speed`                 | Number:Speed         | Average wind speed                                       |
| `current#wind-gust`                  | Number:Speed         | Highest wind speed                                       |
| `current#wind-direction`             | Number:Angle         | Direction that the wind comes from                       |
| `current#solar-radiation`            | Number:Intensity     | Power of the sunlight per area                           |
| `current#illuminance`                | Number:Illuminance   | Brightness of the daylight                               |
| `current#uv-index`                   | Number               | Ultraviolet index                                        |
| `current#precipitation-today`        | Number:Length        | Precipitation since midnight                             |
| `current#precipitation-yesterday`    | Number:Length        | Precipitation of yesterday                               |
| `current#lightning-count-1h`         | Number               | Lightning strikes in the last hour                       |
| `current#lightning-count-3h`         | Number               | Lightning strikes in the last 3 hours                    |
| `current#last-strike-time`           | DateTime             | Time of the last lightning strike                        |
| `current#last-strike-distance`       | Number:Length        | Distance of the last lightning strike                    |

WeatherFlow can correct the precipitation with data from nearby sources, so `precipitation-today` and `precipitation-yesterday` can differ from the measurements of the Tempest.

The channel groups `hourly` and `daily` contain the forecast as time series, with one value for each hour or day.
To use the future values in charts and rules, store the Items with a persistence service that supports forecasts, such as InfluxDB or an SQL database, and the `forecast` strategy.

| Channel                            | Item Type            | Description                         |
|------------------------------------|----------------------|-------------------------------------|
| `hourly#conditions`                | String               | Description of the weather          |
| `hourly#icon`                      | String               | Name of the weather icon. Advanced. |
| `hourly#temperature`               | Number:Temperature   | Air temperature                     |
| `hourly#feels-like`                | Number:Temperature   | Temperature as it feels             |
| `hourly#humidity`                  | Number:Dimensionless | Relative humidity                   |
| `hourly#sea-level-pressure`        | Number:Pressure      | Air pressure adjusted to sea level  |
| `hourly#precipitation`             | Number:Length        | Amount of precipitation             |
| `hourly#precipitation-probability` | Number:Dimensionless | Probability of precipitation        |
| `hourly#wind-speed`                | Number:Speed         | Average wind speed                  |
| `hourly#wind-gust`                 | Number:Speed         | Highest wind speed                  |
| `hourly#wind-direction`            | Number:Angle         | Direction that the wind comes from  |
| `hourly#uv-index`                  | Number               | Ultraviolet index                   |
| `daily#conditions`                 | String               | Description of the weather          |
| `daily#icon`                       | String               | Name of the weather icon. Advanced. |
| `daily#high-temperature`           | Number:Temperature   | Highest temperature                 |
| `daily#low-temperature`            | Number:Temperature   | Lowest temperature                  |
| `daily#precipitation-probability`  | Number:Dimensionless | Probability of precipitation        |
| `daily#sunrise`                    | DateTime             | Time of sunrise                     |
| `daily#sunset`                     | DateTime             | Time of sunset                      |

The values in `station#json` are in US units if openHAB uses the US measurement system, and in metric units otherwise.

## Full Example

### `weatherflow.things` Example

```java
Bridge weatherflow:hub:home "Tempest Hub" [ serialNumber="HB-00012345" ] {
    Thing tempest garden "Tempest" [ serialNumber="ST-00012345", elevation=230 ]
}
Thing weatherflow:forecast:home "Forecast" [ stationId=12345, token="your-token" ]
```

### `weatherflow.items` Example

```java
Number:Temperature   Garden_Temperature "Temperature [%.1f %unit%]"      <temperature> { channel="weatherflow:tempest:home:garden:temperature" }
Number:Temperature   Garden_Feels_Like  "Feels Like [%.1f %unit%]"       <temperature> { channel="weatherflow:tempest:home:garden:feels-like" }
Number:Dimensionless Garden_Humidity    "Humidity [%.0f %unit%]"         <humidity>    { channel="weatherflow:tempest:home:garden:humidity", unit="%" }
Number:Speed         Garden_Wind        "Wind [%.1f %unit%]"             <wind>        { channel="weatherflow:tempest:home:garden:wind-speed" }
Number:Length        Garden_Rain        "Rain [%.2f %unit%]"             <rain>        { channel="weatherflow:tempest:home:garden:precipitation", unit="mm" }
Number:Length        Garden_Strike      "Last Strike [%.0f %unit%]"                    { channel="weatherflow:tempest:home:garden:last-strike-distance", unit="km" }
Number:Temperature   Hourly_Temperature "Hourly Temperature [%.1f %unit%]" <temperature> { channel="weatherflow:forecast:home:hourly#temperature" }
```

Items in files need the `unit` metadata for units that differ from the default unit of openHAB, such as `unit="mm"`, `unit="km"` or `unit="dBm"`.
Items that are linked in the user interface get these units automatically.

### `weatherflow.rules` Example

```java
rule "Lightning warning"
when
    Channel "weatherflow:tempest:home:garden:lightning-strike" triggered
then
    logInfo("weather", "Lightning strike at a distance of {}", Garden_Strike.state)
end
```

### Rain Today

The Tempest reports the precipitation of each interval.
If a persistence service stores every update of the Item, a rule can add them up:

```java
val rainToday = Garden_Rain.sumSince(now.truncatedTo(ChronoUnit.DAYS))
```

## Troubleshooting

- **The hub is not discovered:** check the network requirements under [Discovery](#discovery). A second program that receives the broadcasts on the openHAB server can also keep them from openHAB.
- **The Tempest is OFFLINE, but the hub is ONLINE:** the hub has not passed on messages of the Tempest for at least 3 minutes. Check the battery and the distance to the hub.
- **The values differ from the Tempest app:** the app shows precipitation and lightning that WeatherFlow has corrected with other stations.

### Many Entries in the Event Log

openHAB logs every change of an Item in `events.log`.
To leave out the weather Items, give them a common prefix and add a filter to the `EVENT` appender in `log4j2.xml`, which is in the `etc` folder of the openHAB userdata.
Insert it before the `PatternLayout` line, and restart openHAB:

```xml
<RegexFilter regex="(?s)Item 'Garden_.*" onMatch="DENY" onMismatch="NEUTRAL"/>
```

Rules, charts and pages still receive all changes.
An Item that is linked to `station#json` adds the most to the log, because each change logs the complete old and new answer of the cloud.

## Upgrading from the WeatherFlow SmartWeather Binding

This binding replaces the `weatherflowsmartweather` binding, which was distributed outside of openHAB.
It has a new ID, so the Things must be added again and the Items linked to the new channels.

1. Uninstall the old binding, or remove its JAR file from the `addons` folder.
1. Install this binding and add the Things from the Inbox.
1. Link the Items to the new channels.
1. Remove the old Things.

| Old Channel or Trigger             | New                                      |
|------------------------------------|------------------------------------------|
| `battery_level`                    | `battery-voltage`                        |
| `epoch`                            | `observation-time`                       |
| `firmware_version`                 | Thing property                           |
| `hub_rssi`                         | `hub-rssi`                               |
| `lastReport`                       | `observation-time` of the Tempest        |
| `precipitation_type`               | `precipitation-type`, with new values    |
| `rain_accumulated`                 | `precipitation`                          |
| `report_interval`                  | `report-interval`                        |
| `sensor_status`                    | `sensor-status`                          |
| `solar_radiation`                  | `solar-radiation`                        |
| `strike_count`                     | `lightning-count`                        |
| `strike_distance`                  | `lightning-distance`                     |
| `uv`                               | `uv-index`                               |
| `wind_avg`                         | `wind-speed`                             |
| `wind_direction`                   | `wind-direction`                         |
| `wind_gust`                        | `wind-gust`                              |
| `wind_lull`                        | `wind-lull`                              |
| `wind_sample_interval`             | `wind-sample-interval`                   |
| `station_name` of the forecast     | `station#name`                           |
| `epoch` of the forecast            | `current#observation-time`               |
| `forecast_raw`                     | `station#json`                           |
| `forecast_enriched`                | `station#json`, without the added fields |
| Rapid Wind rule trigger            | Changes of `rapid-wind-speed`            |
| Lightning Strike rule trigger      | Trigger channel `lightning-strike`       |
| Precipitation Started rule trigger | Trigger channel `precipitation-start`    |

Channels that are not listed have the same name as before.
