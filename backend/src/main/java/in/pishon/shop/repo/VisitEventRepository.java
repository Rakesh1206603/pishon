package in.pishon.shop.repo;

import in.pishon.shop.domain.VisitEvent;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface VisitEventRepository extends JpaRepository<VisitEvent, Long> {

    boolean existsByVisitorIdAndStepAndVisitDay(String visitorId, VisitEvent.Step step, LocalDate visitDay);

    @Query("select count(distinct e.visitorId) from VisitEvent e where e.visitDay >= :from")
    long countVisitors(LocalDate from);

    @Query("select e.step, count(distinct e.visitorId) from VisitEvent e where e.visitDay >= :from group by e.step")
    List<Object[]> countByStep(LocalDate from);

    @Query("select e.visitDay, count(distinct e.visitorId) from VisitEvent e where e.visitDay >= :from "
            + "group by e.visitDay order by e.visitDay desc")
    List<Object[]> countByDay(LocalDate from);

    @Query("select e.visitorId from VisitEvent e where e.visitDay >= :from "
            + "group by e.visitorId order by max(e.createdAt) desc")
    List<String> recentVisitors(LocalDate from, Pageable pageable);

    List<VisitEvent> findByVisitorIdInAndVisitDayGreaterThanEqualOrderByCreatedAt(
            Collection<String> visitorIds, LocalDate from);
}
