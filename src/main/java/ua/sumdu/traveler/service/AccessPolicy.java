package ua.sumdu.traveler.service;

import org.springframework.stereotype.Component;
import ua.sumdu.traveler.domain.TravelPlan;
import ua.sumdu.traveler.service.model.Viewer;

@Component
public class AccessPolicy {
    public boolean canView(TravelPlan plan, Viewer viewer) {
        return plan.isPublicPlan() || canModify(plan, viewer);
    }

    public boolean canModify(TravelPlan plan, Viewer viewer) {
        if (viewer == null || viewer.isAnonymous()) {
            return false;
        }
        return viewer.admin() || plan.isOwnedBy(viewer.userId());
    }

    public boolean canCopy(TravelPlan plan, Viewer viewer) {
        return viewer != null && !viewer.isAnonymous() && canView(plan, viewer);
    }
}
