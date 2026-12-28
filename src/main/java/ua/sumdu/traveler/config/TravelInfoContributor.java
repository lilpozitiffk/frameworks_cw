package ua.sumdu.traveler.config;

import org.springframework.boot.actuate.info.Info;
import org.springframework.boot.actuate.info.InfoContributor;
import org.springframework.stereotype.Component;
import ua.sumdu.traveler.service.StatisticsService;

@Component
public class TravelInfoContributor implements InfoContributor {
    private final StatisticsService statistics;

    public TravelInfoContributor(StatisticsService statistics) {
        this.statistics = statistics;
    }

    @Override
    public void contribute(Info.Builder builder) {
        builder.withDetail("traveler", statistics.overview());
    }
}
