# 1. Download and merge the maps
FROM python:3.13-slim AS map
RUN pip install --no-cache-dir osmium
WORKDIR /map
ADD https://download.geofabrik.de/europe/netherlands/utrecht-latest.osm.pbf utrecht.osm.pbf
ADD https://download.geofabrik.de/europe/netherlands/noord-holland-latest.osm.pbf noord-holland.osm.pbf
COPY merge_maps.py .
RUN python merge_maps.py utrecht.osm.pbf noord-holland.osm.pbf utrecht-noord-holland.osm.pbf

# 2. Build the app and prepare the map
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src src
RUN mvn -B package -DskipTests
COPY --from=map /map/utrecht-noord-holland.osm.pbf data/
RUN java -Xmx2g -Dspring.context.exit=onRefresh -jar target/*.jar

# 3. Keep only what is needed to run
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build --chown=1000:1000 /app/target/*.jar app.jar
COPY --from=build --chown=1000:1000 /app/data/graph-cache-utrecht-noord-holland data/graph-cache-utrecht-noord-holland
USER 1000:1000
CMD ["java", "-Xmx350m", "-jar", "app.jar"]