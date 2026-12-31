package nl.rondje.runningroutes;

import com.graphhopper.GraphHopper;
import com.graphhopper.config.Profile;
import com.graphhopper.util.GHUtility;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GraphHopperConfig {

    @Bean
    public GraphHopper graphHopper() {
        GraphHopper hopper = new GraphHopper();
        hopper.setOSMFile("data/utrecht-latest.osm.pbf");
        hopper.setGraphHopperLocation("data/graph-cache");
        hopper.setEncodedValuesString("foot_access, foot_priority, foot_average_speed, "
                + "foot_road_access, hike_rating, mtb_rating, country, road_class");
        hopper.setProfiles(new Profile("foot")
                .setCustomModel(GHUtility.loadCustomModelFromJar("foot.json")));
        hopper.importOrLoad();
        return hopper;
    }
}
