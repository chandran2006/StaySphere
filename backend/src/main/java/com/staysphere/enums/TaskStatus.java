package com.staysphere.enums;

import java.util.Set;

public enum TaskStatus {
    PENDING,
    ASSIGNED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED;

    public static final Set<TaskStatus> OPEN = Set.of(PENDING, ASSIGNED, IN_PROGRESS);

    public boolean isOpen() {
        return OPEN.contains(this);
    }
}
