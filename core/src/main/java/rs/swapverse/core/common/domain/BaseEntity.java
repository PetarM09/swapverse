package rs.swapverse.core.common.domain;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import org.hibernate.Hibernate;

@Getter
@MappedSuperclass
public abstract class BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Ids start from 1 in every table, so the kind of entity has to be the same too. */
    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof BaseEntity that && Hibernate.getClass(this) == Hibernate.getClass(that)
                && getId() != null && getId().equals(that.getId());
    }

    @Override
    public int hashCode() {
        return Hibernate.getClass(this).hashCode();
    }
}
