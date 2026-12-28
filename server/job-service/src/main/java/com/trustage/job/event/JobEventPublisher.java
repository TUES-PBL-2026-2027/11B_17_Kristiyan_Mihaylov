package com.trustage.job.event;

import com.trustage.job.entity.Job;
import com.trustage.job.entity.JobAssignment;
import com.trustage.job.entity.JobRequest;
import com.trustage.job.repository.JobAssignmentRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
    }

    public void publish(JobEventType type, Job job, Long... otherUserIds) {
        Set<Long> userIds = new HashSet<>(List.of(otherUserIds));
        userIds.add(job.getClientId());
        jobAssignmentRepository.findAllByJobId(job.getId())
                .stream()
                .map(JobAssignment::getWorkerId)
                .forEach(userIds::add);

        Long jobRequestId = job.getOffer().getJobRequest().getId();
        eventPublisher.publishEvent(new JobEvent(type, jobRequestId, job.getId(), job.getCompanyId(), userIds));
    }
}
