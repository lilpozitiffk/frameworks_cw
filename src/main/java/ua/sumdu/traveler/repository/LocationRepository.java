package ua.sumdu.traveler.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ua.sumdu.traveler.domain.Location;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LocationRepository extends JpaRepository<Location, UUID> {
    List<Location> findByPlanIdOrderByVisitOrderAsc(UUID planId);

    Optional<Location> findByIdAndPlanId(UUID id, UUID planId);

    @Query("select coalesce(max(l.visitOrder), 0) from Location l where l.plan.id = :planId")
    int findMaxVisitOrder(UUID planId);

    long countByPlanId(UUID planId);

    @Query("select l.name, count(l) from Location l group by l.name order by count(l) desc, l.name asc")
    List<Object[]> popularLocationNames(Pageable pageable);

    @Query(value = "select count(*) from (select travel_plan_id from locations "
            + "group by travel_plan_id having max(visit_order) <> count(*)) gaps", nativeQuery = true)
    long countPlansWithOrderGaps();
}
