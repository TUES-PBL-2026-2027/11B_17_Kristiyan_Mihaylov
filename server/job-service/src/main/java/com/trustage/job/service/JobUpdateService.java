package com.trustage.job.service;

import com.trustage.job.dto.request.CreateJobUpdateRequest;
import com.trustage.job.dto.response.JobUpdateResponse;
import com.trustage.job.dto.response.UpdateStatsResponse;
import com.trustage.job.storage.PhotoFile;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface JobUpdateService {
    JobUpdateResponse create(Long userId, Long jobId, CreateJobUpdateRequest request, List<MultipartFile> photos);

    List<JobUpdateResponse> getByJob(Long userId, Long jobId);

    PhotoFile getPhoto(Long userId, Long jobId, Long photoId);

    UpdateStatsResponse getStats(Long companyId);
}
