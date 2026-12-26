package com.trustage.job.service.assignment;

import com.trustage.job.client.CompanyClient;
import com.trustage.job.client.CompanyRole;
import com.trustage.job.entity.Job;
import com.trustage.job.exception.WorkerNotInCompanyException;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(3)
public class WorkerIsInCompanyRule implements AssignmentRule {
    private final CompanyClient companyClient;

    WorkerIsInCompanyRule(CompanyClient companyClient) {
        this.companyClient = companyClient;
    }

    @Override
    public void check(Job job, Long workerId) {
        companyClient.findRole(job.getCompanyId(), workerId)
                .filter(role -> role == CompanyRole.WORKER)
                .orElseThrow(() -> new WorkerNotInCompanyException(workerId, job.getCompanyId()));
    }
}
