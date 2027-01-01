# 🏃 Running Routes

Tell it how long you want to run and where you start. Get a round trip that brings you back to your own front door.

![Screenshot of a generated running route](docs/Running-Routes.png)


## What it does

- **Plans by time, not distance.** Enter your minutes and your pace, and the app works out how far you can go.
- **Avoids busy roads**, including the sidewalks and cycle paths right next to them.
- **Gives you variety.** Click again for a different route from the same starting point.
- **Goes with you.** Save the route as GPX and open it in an app such as [Organic Maps](https://organicmaps.app).
- **Works on phone and desktop.**

There is no account and no database. The app currently covers the Dutch provinces of Utrecht and Noord-Holland.

## How it works

1. Your minutes and pace are converted to a target distance.
2. [GraphHopper](https://github.com/graphhopper/graphhopper) generates 20 round trips from your starting point.
3. Each one gets a score, based on how close it is to your target distance and how much of it follows busy roads. Up to 500 meters of busy road is fine.
4. The app picks a random route from the best ones, so you don't get the same run every time.

**Finding busy roads.** Sidewalks are often drawn separately on the map, so a path beside a main road looks just as quiet as a path through a park. When the app starts, it checks which paths run parallel to a main road within 25 meters, and treats those as busy too. See [`BusyRoadMarker`](src/main/java/nl/rondje/runningroutes/BusyRoadMarker.java).

## Built with

| Part | Technology |
| --- | --- |
| Backend | Java 21, Spring Boot |
| Routing | GraphHopper |
| Map in the browser | Leaflet, plain HTML, CSS and JavaScript |
| Map data | OpenStreetMap |

## Run it yourself

You need **Java 21**. To combine several provinces, you also need **Python 3.9 or newer**.

### 1. Download a map

Download one or more provinces from [Geofabrik](https://download.geofabrik.de/europe/netherlands.html) (the `.osm.pbf` files) and put them in a folder called `data` in the root of the project.

### 2. Combine the maps

Using just one province? Skip this step and set `routes.map-file` to your file, as described under [Settings](#settings).

```bash
python3 -m venv ~/osm-tools
~/osm-tools/bin/pip install osmium
~/osm-tools/bin/python merge_maps.py \
    data/utrecht-latest.osm.pbf \
    data/noord-holland-latest.osm.pbf \
    data/utrecht-noord-holland.osm.pbf
```

Download the maps on the same day, so that roads on the border match.

### 3. Start the app

```bash
./mvnw spring-boot:run -Dspring-boot.run.jvmArguments="-Xmx2g"
```

Open <http://localhost:8080>. The first start takes longer, because the map has to be processed. After that, the app loads the result from a cache and runs in about 300 MB of Java heap memory.

### Or use Docker

The Docker build downloads and combines the maps for you.

```bash
docker build -t running-routes .
docker run -p 8080:8080 running-routes
```

## Settings

You can change these in `src/main/resources/application.properties`:

| Setting | Meaning |
| --- | --- |
| `routes.map-file` | The map to use |
| `routes.cache-dir` | Where the processed map is stored. Use a new folder for every new map. |

Want stricter or more relaxed routes? Change the values at the top of [`RouteService`](src/main/java/nl/rondje/runningroutes/RouteService.java).

## API

```
GET /api/route?lat=52.0907&lon=5.1214&minutes=30&pace=6&seed=1
```

| Parameter | Meaning |
| --- | --- |
| `lat`, `lon` | Starting point |
| `minutes` | Length of the run, from 5 to 180 |
| `pace` | Minutes per kilometer, from 3 to 12. Use `5.5` for 5:30. Default: 6 |
| `seed` | Any whole number. A different number usually gives a different route. |

The response contains the total distance, the distance along busy roads and all points of the route.

## Ideas for later

- [ ] Fewer stretches that go out and back along the same road
- [ ] Prefer parks and waterside paths
- [ ] Let runners mark streets they want to avoid
- [ ] Enter pace as `5:30` instead of `5.5`
- [ ] Cover all of the Netherlands

## Good to know

Routes are generated automatically from map data, which can be incomplete or out of date. Always trust what you see on the street over what you see on the map.

## Credits

- Map data © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright), available under the Open Database License
- Map extracts by [Geofabrik](https://www.geofabrik.de)
- Routing by [GraphHopper](https://github.com/graphhopper/graphhopper), Apache License 2.0
- Interactive map by [Leaflet](https://leafletjs.com)
