package nl.rondje.runningroutes;

import com.graphhopper.GHRequest;
import com.graphhopper.GHResponse;
import com.graphhopper.GraphHopper;
import com.graphhopper.ResponsePath;
import com.graphhopper.util.Parameters.Algorithms;
import com.graphhopper.util.PointList;
import com.graphhopper.util.shapes.GHPoint;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@RestController
public class RouteController {

    public record Point(double lat, double lon) {}
    public record Route(double kilometers, List<Point> points) {}

    private final GraphHopper hopper;

    public RouteController(GraphHopper hopper) {
        this.hopper = hopper;
    }

    @GetMapping(value = "/api/route", produces = MediaType.APPLICATION_JSON_VALUE)
    public Route generate(
            @RequestParam double lat,
            @RequestParam double lon,
            @RequestParam double minutes,
            @RequestParam(defaultValue = "6.0") double pace,
            @RequestParam(defaultValue = "0") long seed) {

        double targetMeters = minutes / pace * 1000;

        GHRequest request = new GHRequest()
                .addPoint(new GHPoint(lat, lon))
                .setProfile("foot")
                .setAlgorithm(Algorithms.ROUND_TRIP);
        request.putHint(Algorithms.RoundTrip.DISTANCE, targetMeters);
        request.putHint(Algorithms.RoundTrip.SEED, seed);

        GHResponse response = hopper.route(request);
        if (response.hasErrors()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "No route found: " + response.getErrors());
        }

        ResponsePath path = response.getBest();
        PointList pathPoints = path.getPoints();
        List<Point> points = new ArrayList<>();
        for (int i = 0; i < pathPoints.size(); i++) {
            points.add(new Point(pathPoints.getLat(i), pathPoints.getLon(i)));
        }
        return new Route(path.getDistance() / 1000, points);
    }
}
