package rs.swapverse.core.photo.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

/** An uploaded picture. The files on the disk are named by its id, which cannot be guessed. */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "photo")
public class Photo {
    @Id
    private UUID id;

    @Column(nullable = false)
    private Long listingId;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public Photo(UUID id, long listingId) {
        this.id = id;
        this.listingId = listingId;
    }
}
