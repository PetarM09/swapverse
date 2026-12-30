package rs.swapverse.core.market.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import rs.swapverse.core.common.domain.BaseEntity;

/** Saved together with the change it is about, and sent afterwards, so neither can happen without the other. */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "outbox_event")
public class OutboxEvent extends BaseEntity {
    @Column(nullable = false)
    private String aggregateType;

    @Column(nullable = false)
    private long aggregateId;

    @Column(nullable = false)
    private String eventType;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant publishedAt;

    public static OutboxEvent listingChanged(long listingId) {
        OutboxEvent event = new OutboxEvent();
        event.aggregateType = "LISTING";
        event.aggregateId = listingId;
        event.eventType = "CHANGED";
        return event;
    }

    public void published(Instant now) {
        publishedAt = now;
    }
}
