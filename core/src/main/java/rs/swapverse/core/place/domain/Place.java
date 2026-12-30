package rs.swapverse.core.place.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A part of town, or the whole town when the name is the same as the city. The point is its centre. */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "place")
public class Place {
    private static final double EARTH_RADIUS_KM = 6371;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false)
    private String city;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(nullable = false, precision = 9, scale = 6)
    private BigDecimal longitude;

    /**
     * The same formula as in the matching engine and in the database function distance_km. The other place
     * may not be loaded yet, so it is asked through its getters.
     */
    public double distanceKm(Place other) {
        double lat = Math.toRadians(latitude.doubleValue());
        double otherLat = Math.toRadians(other.getLatitude().doubleValue());
        double dLon = Math.toRadians(other.getLongitude().doubleValue() - longitude.doubleValue());
        double h = Math.pow(Math.sin((otherLat - lat) / 2), 2)
                + Math.cos(lat) * Math.cos(otherLat) * Math.pow(Math.sin(dLon / 2), 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.sqrt(h));
    }
}
