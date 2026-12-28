package ua.sumdu.traveler.service.model;

import ua.sumdu.traveler.domain.Location;
import ua.sumdu.traveler.domain.TravelPlan;

import java.util.List;

public record PlanDetails(TravelPlan plan, List<Location> locations, RouteSummary summary, boolean canModify,
                          boolean canCopy) {
}
