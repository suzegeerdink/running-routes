package nl.rondje.runningroutes;

import com.graphhopper.GHRequest;
import com.graphhopper.GHResponse;
import com.graphhopper.GraphHopper;
import com.graphhopper.ResponsePath;
import com.graphhopper.util.CustomModel;
import com.graphhopper.util.DistanceCalcEarth;
import com.graphhopper.util.Parameters.Algorithms;
import com.graphhopper.util.PointList;
import com.graphhopper.util.details.PathDetail;
import com.graphhopper.util.shapes.GHPoint;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.graphhopper.json.Statement.If;
import static com.graphhopper.json.Statement.Op.MULTIPLY;

@Service
public class RouteService {

    public record Point(double lat, double lon) {}
    public record Route(double kilometers, double busyKilometers, List<Point> points) {}
    private record Candidate(double score, Route route) {}

    private static final int ATTEMPTS = 20;
    private static final double BUSY_PENALTY = 3;
    private static final double ALLOWED_BUSY_METERS = 500;
    private static final double GOOD_ENOUGH_METERS = 300;


    private final GraphHopper hopper;

    public RouteService(GraphHopper hopper) {
        this.hopper = hopper;
    }

    public Route findBestRoute(double lat, double lon, double targetMeters, long seed) {
        List<Candidate> candidates = new ArrayList<>();
        String error = "";

        for (int i = 0; i < ATTEMPTS; i++) {
            GHResponse response = hopper.route(createRequest(lat, lon, targetMeters, seed + i));
            if (response.hasErrors()) {
                error = response.getErrors().toString();
                continue;
            }
            ResponsePath path = response.getBest();
            double busyMeters = calculateBusyMeters(path);
            double tooBusyMeters = Math.max(0, busyMeters - ALLOWED_BUSY_METERS);
            double score = Math.abs(path.getDistance() - targetMeters) + BUSY_PENALTY * tooBusyMeters;
            candidates.add(new Candidate(score, new Route(
                    path.getDistance() / 1000, busyMeters / 1000, toPoints(path.getPoints()))));
        }

        if (candidates.isEmpty()) {
            throw new IllegalArgumentException("No route found: " + error);
        }

        double bestScore = candidates.stream().mapToDouble(Candidate::score).min().orElseThrow();
        List<Candidate> goodOnes = candidates.stream()
                .filter(candidate -> candidate.score() <= bestScore + GOOD_ENOUGH_METERS)
                .toList();
        return goodOnes.get(new Random(seed).nextInt(goodOnes.size())).route();
    }

    private GHRequest createRequest(double lat, double lon, double targetMeters, long seed) {
        CustomModel avoidBusyRoads = new CustomModel()
                .addToPriority(If("busy_road", MULTIPLY, "0.3"));

        GHRequest request = new GHRequest()
                .addPoint(new GHPoint(lat, lon))
                .setProfile("foot")
                .setAlgorithm(Algorithms.ROUND_TRIP)
                .setCustomModel(avoidBusyRoads)
                .setPathDetails(List.of("busy_road"));
        request.putHint(Algorithms.RoundTrip.DISTANCE, targetMeters);
        request.putHint(Algorithms.RoundTrip.SEED, seed);
        return request;
    }

    private double calculateBusyMeters(ResponsePath path) {
        PointList points = path.getPoints();
        double meters = 0;
        for (PathDetail detail : path.getPathDetails().get("busy_road")) {
            if (!Boolean.TRUE.equals(detail.getValue())) {
                continue;
            }
            for (int i = detail.getFirst(); i < detail.getLast(); i++) {
                meters += DistanceCalcEarth.DIST_EARTH.calcDist(
                        points.getLat(i), points.getLon(i),
                        points.getLat(i + 1), points.getLon(i + 1));
            }
        }
        return meters;
    }

    private List<Point> toPoints(PointList pathPoints) {
        List<Point> points = new ArrayList<>();
        for (int i = 0; i < pathPoints.size(); i++) {
            points.add(new Point(pathPoints.getLat(i), pathPoints.getLon(i)));
        }
        return points;
    }
}
