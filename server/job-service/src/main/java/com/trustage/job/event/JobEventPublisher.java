package com.trustage.job.event;

import com.trustage.job.entity.Job;
import com.trustage.job.entity.JobAssignment;
import com.trustage.job.entity.JobRequest;
import com.trustage.job.notification.NotificationEvent;
import com.trustage.job.notification.NotificationType;
import com.trustage.job.repository.JobAssignmentRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Component
public class JobEventPublisher {
    private final ApplicationEventPublisher eventPublisher;
    private final JobAssignmentRepository jobAssignmentRepository;

    JobEventPublisher(ApplicationEventPublisher eventPublisher, JobAssignmentRepository jobAssignmentRepository) {
        this.eventPublisher = eventPublisher;
        this.jobAssignmentRepository = jobAssignmentRepository;
    }

    public void publish(JobEventType type, JobRequest jobRequest) {
        Set<Long> userIds = Set.copyOf(List.of(jobRequest.getClientId(), jobRequest.getWorkerId()));
        eventPublisher.publishEvent(new JobEvent(type, jobRequest.getId(), null, jobRequest.getCompanyId(), userIds));

        switch (type) {
            case REQUEST_CREATED -> notify(NotificationType.INSPECTION_BOOKED, jobRequest, jobRequest.getWorkerId());
            case OFFER_CREATED -> notify(NotificationType.OFFER_RECEIVED, jobRequest, jobRequest.getClientId());
            default -> { }
        }
    }

    public void publish(JobEventType type, Job job, Long... otherUserIds) {
        List<Long> workerIds = jobAssignmentRepository.findAllByJobId(job.getId())
                .stream()
                .map(JobAssignment::getWorkerId)
                .toList();
        Set<Long> userIds = new HashSet<>(List.of(otherUserIds));
        userIds.add(job.getClientId());
        userIds.addAll(workerIds);

        Long jobRequestId = job.getOffer().getJobRequest().getId();
        eventPublisher.publishEvent(new JobEvent(type, jobRequestId, job.getId(), job.getCompanyId(), userIds));

        switch (type) {
            case OFFER_ACCEPTED -> {
                Set<Long> team = new HashSet<>(workerIds);
                team.add(job.getOffer().getCreatedBy());
                notify(NotificationType.OFFER_ACCEPTED, job, team);
            }
            case UPDATE_POSTED -> notify(NotificationType.UPDATE_POSTED, job, Set.of(job.getClientId()));
            case JOB_STATUS_CHANGED -> notifyAboutStatus(job);
            default -> { }
        }
    }

    private void notifyAboutStatus(Job job) {
        switch (job.getJobStatus()) {
            case IN_PROGRESS -> notify(NotificationType.JOB_STARTED, job, Set.of(job.getClientId()));
            case COMPLETED -> notify(NotificationType.JOB_COMPLETED, job, Set.of(job.getClientId()));
            default -> { }
        }
    }

    private void notify(NotificationType type, JobRequest jobRequest, Long recipientId) {
        notify(type, jobRequest.getId(), null, Set.of(recipientId));
    }

    private void notify(NotificationType type, Job job, Set<Long> recipientIds) {
        notify(type, job.getOffer().getJobRequest().getId(), job.getId(), recipientIds);
    }

    private void notify(NotificationType type, Long jobRequestId, Long jobId, Set<Long> recipientIds) {
        eventPublisher.publishEvent(new NotificationEvent(
                UUID.randomUUID(), Instant.now(), type, jobRequestId, jobId, recipientIds));
    }
}
