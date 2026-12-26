package com.trustage.job.entity.enums;

public enum JobStatus {
    SCHEDULED,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED;

    public boolean canChangeTo(JobStatus next) {
        return switch (this) {
            case SCHEDULED -> next == IN_PROGRESS || next == CANCELLED;
            case IN_PROGRESS -> next == COMPLETED || next == CANCELLED;
            case COMPLETED, CANCELLED -> false;
        };
    }

    public boolean isActive() {
        return this == SCHEDULED || this == IN_PROGRESS;
    }
}
