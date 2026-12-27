package com.trustage.job.dto.response;

import com.trustage.job.entity.JobUpdatePhoto;

public record JobUpdatePhotoResponse(Long id, String contentType) {

    public static JobUpdatePhotoResponse from(JobUpdatePhoto photo) {
        return new JobUpdatePhotoResponse(photo.getId(), photo.getContentType());
    }
}
