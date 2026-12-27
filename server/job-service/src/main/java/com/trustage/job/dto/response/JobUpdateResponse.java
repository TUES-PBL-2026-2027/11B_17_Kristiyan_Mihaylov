package com.trustage.job.dto.response;

import com.trustage.job.entity.JobUpdate;

import java.time.Instant;
import java.util.List;

public record JobUpdateResponse(Long id,
                                Long jobId,
                                Long authorId,
                                String comment,
                                List<JobUpdatePhotoResponse> photos,
                                boolean late,
                                Instant createdAt) {

    public static JobUpdateResponse from(JobUpdate update) {
        return new JobUpdateResponse(
                update.getId(),
                update.getJob().getId(),
                update.getAuthorId(),
                update.getComment(),
                update.getPhotos()
                        .stream()
                        .map(JobUpdatePhotoResponse::from)
                        .toList(),
                update.isLate(),
                update.getCreatedAt()
        );
    }
}
