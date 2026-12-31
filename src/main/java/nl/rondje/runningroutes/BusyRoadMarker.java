package nl.rondje.runningroutes;

import com.graphhopper.GraphHopper;
import com.graphhopper.routing.ev.BooleanEncodedValue;
import com.graphhopper.routing.ev.EnumEncodedValue;
import com.graphhopper.routing.ev.RoadClass;
import com.graphhopper.routing.util.AllEdgesIterator;
import com.graphhopper.util.AngleCalc;
import com.graphhopper.util.DistanceCalcEarth;
import com.graphhopper.util.FetchMode;
import com.graphhopper.util.PointList;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Marks busy roads, and the sidewalks and cycleways that run alongside them. */
public class BusyRoadMarker {

    public static final String KEY = "busy_road";

    private static final Set<RoadClass> BUSY = EnumSet.of(
            RoadClass.TRUNK, RoadClass.PRIMARY, RoadClass.SECONDARY, RoadClass.TERTIARY);
    private static final Set<RoadClass> SIDE_PATHS = EnumSet.of(
            RoadClass.FOOTWAY, RoadClass.CYCLEWAY, RoadClass.PATH, RoadClass.PEDESTRIAN);

    private static final double MAX_DISTANCE_METERS = 25;
    private static final double MAX_ANGLE_DEGREES = 25;
    private static final double SAMPLE_METERS = 10;
    private static final double CELL_LAT = 0.0003;
    private static final double CELL_LON = 0.0006;

    private record Sample(double lat, double lon, double heading) {}
    private record Cell(int row, int column) {}

    private final Map<Cell, List<Sample>> busySamples = new HashMap<>();

    public void mark(GraphHopper hopper) {
        EnumEncodedValue<RoadClass> roadClass = hopper.getEncodingManager()
                .getEnumEncodedValue(RoadClass.KEY, RoadClass.class);
        BooleanEncodedValue busyRoad = hopper.getEncodingManager().getBooleanEncodedValue(KEY);

        AllEdgesIterator edges = hopper.getBaseGraph().getAllEdges();
        while (edges.next()) {
            boolean busy = BUSY.contains(edges.get(roadClass));
            edges.set(busyRoad, busy);
            if (busy) {
                for (Sample sample : sample(edges.fetchWayGeometry(FetchMode.ALL))) {
                    busySamples.computeIfAbsent(cellOf(sample), cell -> new ArrayList<>()).add(sample);
                }
            }
        }

        edges = hopper.getBaseGraph().getAllEdges();
        while (edges.next()) {
            if (SIDE_PATHS.contains(edges.get(roadClass))
                    && runsAlongBusyRoad(edges.fetchWayGeometry(FetchMode.ALL))) {
                edges.set(busyRoad, true);
            }
        }
        busySamples.clear();
    }

    private boolean runsAlongBusyRoad(PointList geometry) {
        List<Sample> samples = sample(geometry);
        long alongside = samples.stream().filter(this::isNextToBusyRoad).count();
        return !samples.isEmpty() && alongside * 2 >= samples.size();
    }

    private boolean isNextToBusyRoad(Sample sample) {
        Cell center = cellOf(sample);
        for (int row = center.row() - 1; row <= center.row() + 1; row++) {
            for (int column = center.column() - 1; column <= center.column() + 1; column++) {
                for (Sample busy : busySamples.getOrDefault(new Cell(row, column), List.of())) {
                    if (isParallel(sample, busy) && distance(sample, busy) <= MAX_DISTANCE_METERS) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean isParallel(Sample a, Sample b) {
        double difference = Math.abs(a.heading() - b.heading()) % 180;
        return Math.min(difference, 180 - difference) <= MAX_ANGLE_DEGREES;
    }

    private double distance(Sample a, Sample b) {
        return DistanceCalcEarth.DIST_EARTH.calcDist(a.lat(), a.lon(), b.lat(), b.lon());
    }

    private Cell cellOf(Sample sample) {
        return new Cell((int) Math.floor(sample.lat() / CELL_LAT), (int) Math.floor(sample.lon() / CELL_LON));
    }

    /** Places a point with a direction roughly every 10 meters along a road. */
    private List<Sample> sample(PointList geometry) {
        List<Sample> samples = new ArrayList<>();
        for (int i = 1; i < geometry.size(); i++) {
            double fromLat = geometry.getLat(i - 1);
            double fromLon = geometry.getLon(i - 1);
            double toLat = geometry.getLat(i);
            double toLon = geometry.getLon(i);
            double length = DistanceCalcEarth.DIST_EARTH.calcDist(fromLat, fromLon, toLat, toLon);
            if (length == 0) {
                continue;
            }
            double heading = AngleCalc.ANGLE_CALC.calcAzimuth(fromLat, fromLon, toLat, toLon);
            int steps = (int) Math.ceil(length / SAMPLE_METERS);
            for (int step = 0; step < steps; step++) {
                double part = (step + 0.5) / steps;
                samples.add(new Sample(fromLat + part * (toLat - fromLat), fromLon + part * (toLon - fromLon), heading));
            }
        }
        return samples;
    }
}
