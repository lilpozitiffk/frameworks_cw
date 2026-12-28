package ua.sumdu.traveler.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import ua.sumdu.traveler.domain.TravelPlan;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TravelPlanRepository extends JpaRepository<TravelPlan, UUID>, JpaSpecificationExecutor<TravelPlan> {
    @Override
    @EntityGraph(attributePaths = "owner")
    Page<TravelPlan> findAll(Specification<TravelPlan> spec, Pageable pageable);

    @EntityGraph(attributePaths = "owner")
    Optional<TravelPlan> findWithOwnerById(UUID id);

    @Query("select count(p) from TravelPlan p where p.isPublic = true")
    long countPublic();

    long countByOwnerIsNull();

    long countByOwnerId(Long ownerId);

    @Query("select p.currency, count(p), coalesce(sum(p.budget), 0), coalesce(avg(p.budget), 0) "
            + "from TravelPlan p group by p.currency order by count(p) desc")
    List<Object[]> budgetByCurrency();

    @Query("select o.username, count(p) from TravelPlan p join p.owner o group by o.username order by count(p) desc")
    List<Object[]> plansPerOwner();
}
