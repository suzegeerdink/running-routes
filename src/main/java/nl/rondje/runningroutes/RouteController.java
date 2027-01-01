package nl.rondje.runningroutes;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class RouteController {

    private final RouteService routeService;

    public RouteController(RouteService routeService) {
        this.routeService = routeService;
    }

    @GetMapping(value = "/api/route", produces = MediaType.APPLICATION_JSON_VALUE)
    public RouteService.Route generate(
            @RequestParam double lat,
            @RequestParam double lon,
            @RequestParam double minutes,
            @RequestParam(defaultValue = "6.0") double pace,
            @RequestParam(defaultValue = "0") long seed) {
        if (!(minutes >= 5 && minutes <= 180) || !(pace >= 3 && pace <= 12)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Minutes or pace out of range");
        } try {
            return routeService.findBestRoute(lat, lon, minutes / pace * 1000, seed);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }
}
