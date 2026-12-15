/*
 * MIT License
 * Copyright (c) 2006-2025 JMockit developers
 * See LICENSE file for full license text.
 */
package petclinic.util;

import static jakarta.persistence.GenerationType.IDENTITY;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;

import java.io.Serializable;

/**
 * Base class for all entity types, containing the id property, which is automatically generated.
 */
@MappedSuperclass
public class BaseEntity implements Serializable {
    /** The serial version uid. */
    private static final long serialVersionUID = 1L;
    /** The id. */
    @Id
    @GeneratedValue(strategy = IDENTITY)
    protected Integer id;

    /**
     * Instantiates a new base entity.
     */
    public BaseEntity() {
    }

    /**
     * Gets the id.
     *
     * @return the id
     */
    public Integer getId() {
        return id;
    }

    /**
     * Sets the id.
     *
     * @param id
     *            the id
     */
    public void setId(Integer id) {
        this.id = id;
    }

    /**
     * Checks if is new.
     *
     * @return true, if successful
     */
    public boolean isNew() {
        return id == null;
    }

    @SuppressWarnings("NonFinalFieldReferenceInEquals")
    @Override
    public final boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof BaseEntity)) {
            return false;
        }

        BaseEntity otherEntity = (BaseEntity) other;

        return id != null ? id.equals(otherEntity.id) : otherEntity.id == null;
    }

    @SuppressWarnings("NonFinalFieldReferencedInHashCode")
    @Override
    public final int hashCode() {
        return id == null ? -1 : id;
    }
}
