package com.trustage.job.service;

import com.trustage.job.dto.request.CreateJobUpdateRequest;
import com.trustage.job.dto.response.JobUpdateResponse;
import com.trustage.job.entity.Job;
import com.trustage.job.entity.JobUpdate;
import com.trustage.job.entity.JobUpdatePhoto;
import com.trustage.job.exception.InvalidPhotoException;
import com.trustage.job.exception.JobNotActiveException;
import com.trustage.job.exception.PhotoNotFoundException;
import com.trustage.job.repository.JobUpdatePhotoRepository;
import com.trustage.job.repository.JobUpdateRepository;
import com.trustage.job.storage.PhotoFile;
import com.trustage.job.storage.PhotoStorage;
import com.trustage.job.storage.PhotoType;
import org.springframework.core.io.Resource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

@Service
public class JobUpdateServiceImplementation implements JobUpdateService {
    private static final int MAX_PHOTOS = 5;

    private final JobUpdateRepository jobUpdateRepository;
    private final JobAccess jobAccess;
    private final PhotoStorage photoStorage;
    private final JobUpdatePhotoRepository jobUpdatePhotoRepository;

    public JobUpdateServiceImplementation(JobUpdateRepository jobUpdateRepository,
                                          JobAccess jobAccess,
                                          PhotoStorage photoStorage,
                                          JobUpdatePhotoRepository jobUpdatePhotoRepository) {
        this.jobUpdateRepository = jobUpdateRepository;
        this.jobAccess = jobAccess;
        this.photoStorage = photoStorage;
        this.jobUpdatePhotoRepository = jobUpdatePhotoRepository;
    }

    @Override
    @Transactional
    public JobUpdateResponse create(Long userId, Long jobId, CreateJobUpdateRequest request, List<MultipartFile> photos) {
        JobUpdate update = new JobUpdate();
        Job job = this.jobAccess.findVisibleJob(userId, jobId);

        if (!this.jobAccess.canWorkOn(userId, job)) {
            throw new AccessDeniedException("Only the company can post updates");
        }

        if (!job.getJobStatus().isActive()) {
            throw new JobNotActiveException(jobId);
        }

        if (photos.size() > MAX_PHOTOS) {
            throw new InvalidPhotoException("An update can have up to " + MAX_PHOTOS + " photos");
        }

        update.setJob(job);
        update.setComment(request.comment());
        update.setAuthorId(userId);

        try {
            photos.forEach(photo -> addPhoto(update, photo));
            JobUpdate saved = this.jobUpdateRepository.saveAndFlush(update);
            return JobUpdateResponse.from(saved);
        } catch (RuntimeException e) {
            update.getPhotos().forEach(photo -> this.photoStorage.delete(photo.getFileName()));
            throw e;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<JobUpdateResponse> getByJob(Long userId, Long jobId) {
        this.jobAccess.findVisibleJob(userId, jobId);
        return this.jobUpdateRepository.findAllByJobIdOrderByCreatedAtDesc(jobId)
                .stream()
                .map(JobUpdateResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PhotoFile getPhoto(Long userId, Long jobId, Long photoId) {
        this.jobAccess.findVisibleJob(userId, jobId);
        JobUpdatePhoto photo = jobUpdatePhotoRepository.findByIdAndJobUpdateJobId(photoId, jobId)
                .orElseThrow(() -> new PhotoNotFoundException(photoId));
        Resource content = this.photoStorage.load(photo.getFileName());
        return new PhotoFile(content, photo.getContentType());
    }

    private void addPhoto(JobUpdate update, MultipartFile photo) {

        try {
            byte[] content = photo.getBytes();
            PhotoType type = PhotoType.of(content);
            String fileName = this.photoStorage.save(content, type.getExtension());

            JobUpdatePhoto jobUpdatePhoto = new JobUpdatePhoto();
            jobUpdatePhoto.setJobUpdate(update);
            jobUpdatePhoto.setFileName(fileName);
            jobUpdatePhoto.setContentType(type.getContentType());
            update.getPhotos().add(jobUpdatePhoto);
        }

        catch (IOException e) {
            throw new UncheckedIOException(e);
        }

    }
}
