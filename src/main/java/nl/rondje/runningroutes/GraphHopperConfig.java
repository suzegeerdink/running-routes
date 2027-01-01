package nl.rondje.runningroutes;

import com.graphhopper.GraphHopper;
import com.graphhopper.config.Profile;
import com.graphhopper.routing.ev.DefaultImportRegistry;
import com.graphhopper.routing.ev.ImportRegistry;
import com.graphhopper.routing.ev.ImportUnit;
import com.graphhopper.routing.ev.SimpleBooleanEncodedValue;
import com.graphhopper.util.GHUtility;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.beans.factory.annotation.Value;

@Configuration
public class GraphHopperConfig {

    @Bean
    public GraphHopper graphHopper(
            @Value("${routes.map-file}") String mapFile,
            @Value("${routes.cache-dir}") String cacheDir) {
        GraphHopper hopper = new GraphHopper();
        hopper.setOSMFile(mapFile);
        hopper.setGraphHopperLocation(cacheDir);
        hopper.setImportRegistry(registryWithBusyRoads());
        hopper.setEncodedValuesString("foot_access, foot_priority, foot_average_speed, "
                + "foot_road_access, hike_rating, mtb_rating, country, road_class, busy_road");
        hopper.setProfiles(new Profile("foot")
                .setCustomModel(GHUtility.loadCustomModelFromJar("foot.json")));
        hopper.importOrLoad();
        new BusyRoadMarker().mark(hopper);
        return hopper;
    }

    private ImportRegistry registryWithBusyRoads() {
        ImportRegistry defaults = new DefaultImportRegistry();
        return name -> BusyRoadMarker.KEY.equals(name)
                ? ImportUnit.create(name, props -> new SimpleBooleanEncodedValue(name), null)
                : defaults.createImportUnit(name);
    }
}
