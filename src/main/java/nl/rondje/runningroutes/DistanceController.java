package nl.rondje.runningroutes;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DistanceController {

    public record Distance(double minutes, double pace, double kilometers) {}

    @GetMapping("/api/distance")
    public Distance calculate(
            @RequestParam double minutes,
            @RequestParam(defaultValue = "6.0") double pace) {
        return new Distance(minutes, pace, minutes / pace);
    }
}
