package in.pishon.shop.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;

/**
 * One step an anonymous visitor reached on one day. Holds no personal details:
 * the id is a random value kept in the visitor's own browser.
 */
@Entity
@Table(name = "visit_event",
        uniqueConstraints = @UniqueConstraint(columnNames = {"visitor_id", "step", "visit_day"}),
        indexes = @Index(columnList = "visit_day"))
@Getter
@NoArgsConstructor
public class VisitEvent {

    /** Declared in journey order. */
    public enum Step { VISIT, PRODUCT, CART, CHECKOUT, REVIEW, ORDER }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "visitor_id", nullable = false, length = 36)
    private String visitorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Step step;

    /** The date in India, so "today" matches the owner's day. */
    @Column(name = "visit_day", nullable = false)
    private LocalDate visitDay;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public VisitEvent(String visitorId, Step step, LocalDate visitDay) {
        this.visitorId = visitorId;
        this.step = step;
        this.visitDay = visitDay;
    }
}
