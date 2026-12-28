package in.pishon.shop.admin;

import in.pishon.shop.domain.VisitEvent;
import in.pishon.shop.repo.VisitEventRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/visits")
public class AdminVisitController {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final VisitEventRepository visits;

    public AdminVisitController(VisitEventRepository visits) {
        this.visits = visits;
    }

    public record StepCount(VisitEvent.Step step, long visitors) {}

    public record DayCount(LocalDate date, long visitors) {}

    /** "visitor" is only the first part of the random id, enough to tell rows apart. */
    public record Journey(String visitor, Instant firstSeen, Instant lastSeen, List<VisitEvent.Step> steps) {}

    public record Summary(int days, long visitorsToday, long visitors,
                          List<StepCount> steps, List<DayCount> daily, List<Journey> journeys) {}

    @GetMapping
    public Summary summary(@RequestParam(defaultValue = "30") int days) {
        int span = Math.max(1, Math.min(days, 365));
        LocalDate today = LocalDate.now(IST);
        LocalDate from = today.minusDays(span - 1L);

        Map<VisitEvent.Step, Long> byStep = new EnumMap<>(VisitEvent.Step.class);
        for (Object[] row : visits.countByStep(from)) {
            byStep.put((VisitEvent.Step) row[0], (Long) row[1]);
        }
        List<StepCount> steps = Arrays.stream(VisitEvent.Step.values())
                .map(s -> new StepCount(s, byStep.getOrDefault(s, 0L)))
                .toList();

        List<DayCount> daily = visits.countByDay(from).stream()
                .map(row -> new DayCount((LocalDate) row[0], (Long) row[1]))
                .toList();

        return new Summary(span, visits.countVisitors(today), visits.countVisitors(from),
                steps, daily, journeys(from));
    }

    private List<Journey> journeys(LocalDate from) {
        List<String> ids = visits.recentVisitors(from, PageRequest.of(0, 20));
        if (ids.isEmpty()) {
            return List.of();
        }
        Map<String, List<VisitEvent>> byVisitor = visits
                .findByVisitorIdInAndVisitDayGreaterThanEqualOrderByCreatedAt(ids, from).stream()
                .collect(Collectors.groupingBy(VisitEvent::getVisitorId));

        return ids.stream().map(id -> {
            List<VisitEvent> events = byVisitor.get(id);
            List<VisitEvent.Step> steps = events.stream().map(VisitEvent::getStep)
                    .distinct().sorted().toList();
            return new Journey(id.substring(0, 8), events.get(0).getCreatedAt(),
                    events.get(events.size() - 1).getCreatedAt(), steps);
        }).toList();
    }
}
