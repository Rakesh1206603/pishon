package in.pishon.shop.web;

import in.pishon.shop.domain.VisitEvent;
import in.pishon.shop.repo.VisitEventRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.ZoneId;

@RestController
@RequestMapping("/api/visits")
public class VisitController {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final VisitEventRepository visits;

    public VisitController(VisitEventRepository visits) {
        this.visits = visits;
    }

    public record VisitRequest(
            @NotNull @Pattern(regexp = "[0-9a-fA-F-]{36}") String visitorId,
            @NotNull VisitEvent.Step step) {}

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void record(@Valid @RequestBody VisitRequest request) {
        LocalDate today = LocalDate.now(IST);
        if (visits.existsByVisitorIdAndStepAndVisitDay(request.visitorId(), request.step(), today)) {
            return;
        }
        try {
            visits.save(new VisitEvent(request.visitorId(), request.step(), today));
        } catch (DataIntegrityViolationException alreadyCounted) {
            // Two requests for the same step arrived together.
        }
    }
}
