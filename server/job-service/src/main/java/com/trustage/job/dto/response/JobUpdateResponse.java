package com.trustage.job.dto.response;

import com.trustage.job.entity.JobUpdate;

import java.time.Instant;

public record JobUpdateResponse(Long id,
                                Long jobId,
                                Long authorId,
                                String comment,
                                Instant createdAt) {

    public static JobUpdateResponse from(JobUpdate update) {
        return new JobUpdateResponse(
                update.getId(),
                update.getJob().getId(),
                update.getAuthorId(),
                update.getComment(),
                update.getCreatedAt()
        );
    }
}
