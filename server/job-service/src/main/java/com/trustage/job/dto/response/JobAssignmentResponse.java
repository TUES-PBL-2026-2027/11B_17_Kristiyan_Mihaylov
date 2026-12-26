package com.trustage.job.dto.response;

import com.trustage.job.entity.JobAssignment;

import java.time.Instant;

public record JobAssignmentResponse(Long id,
                                    Long jobId,
                                    Long workerId,
                                    Long assignedBy,
                                    Instant assignedAt) {

    public static JobAssignmentResponse from(JobAssignment assignment) {
        return new JobAssignmentResponse(
                assignment.getId(),
                assignment.getJob().getId(),
                assignment.getWorkerId(),
                assignment.getAssignedBy(),
                assignment.getAssignedAt()
        );
    }
}
