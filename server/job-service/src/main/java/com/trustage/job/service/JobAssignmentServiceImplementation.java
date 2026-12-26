package com.trustage.job.service;

import com.trustage.job.dto.request.AssignWorkerRequest;
import com.trustage.job.dto.response.JobAssignmentResponse;
import com.trustage.job.dto.response.JobResponse;
import com.trustage.job.entity.Job;
import com.trustage.job.entity.JobAssignment;
import com.trustage.job.exception.AssignmentNotFoundException;
import com.trustage.job.exception.JobNotActiveException;
import com.trustage.job.repository.JobAssignmentRepository;
import com.trustage.job.service.assignment.AssignmentRule;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class JobAssignmentServiceImplementation implements JobAssignmentService {
    private final JobAssignmentRepository jobAssignmentRepository;
    private final JobAccess jobAccess;
    private final List<AssignmentRule> assignmentRules;

    JobAssignmentServiceImplementation(JobAssignmentRepository jobAssignmentRepository,
                                       JobAccess jobAccess,
                                       List<AssignmentRule> assignmentRules) {
        this.jobAssignmentRepository = jobAssignmentRepository;
        this.jobAccess = jobAccess;
        this.assignmentRules = assignmentRules;
    }

    @Override
    @Transactional
    public JobAssignmentResponse assign(Long userId, Long jobId, AssignWorkerRequest request) {
        Job job = jobAccess.findManagedJob(userId, jobId);
        assignmentRules.forEach(rule -> rule.check(job, request.workerId()));

        JobAssignment assignment = new JobAssignment();
        assignment.setJob(job);
        assignment.setWorkerId(request.workerId());
        assignment.setAssignedBy(userId);
        return JobAssignmentResponse.from(jobAssignmentRepository.save(assignment));
    }

    @Override
    @Transactional
    public void remove(Long userId, Long jobId, Long workerId) {
        Job job = jobAccess.findManagedJob(userId, jobId);

        if (!job.getJobStatus().isActive()) {
            throw new JobNotActiveException(jobId);
        }

        JobAssignment assignment = jobAssignmentRepository.findByJobIdAndWorkerId(jobId, workerId)
                .orElseThrow(() -> new AssignmentNotFoundException(workerId, jobId));
        jobAssignmentRepository.delete(assignment);
    }

    @Override
    @Transactional(readOnly = true)
    public List<JobAssignmentResponse> getByJob(Long userId, Long jobId) {
        jobAccess.findVisibleJob(userId, jobId);
        return jobAssignmentRepository.findAllByJobId(jobId)
                .stream()
                .map(JobAssignmentResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<JobResponse> getMyJobs(Long workerId) {
        return jobAssignmentRepository.findAllByWorkerId(workerId)
                .stream()
                .map(JobAssignment::getJob)
                .map(JobResponse::from)
                .toList();
    }
}
