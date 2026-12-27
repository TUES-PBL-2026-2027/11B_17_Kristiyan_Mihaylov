package com.trustage.job.service.assignment;

import com.trustage.job.client.CompanyClient;
import com.trustage.job.client.CompanyRole;
import com.trustage.job.entity.Job;
import com.trustage.job.exception.WorkerNotInCompanyException;

public class WorkerIsInCompanyRule extends AssignmentRule {
    private final CompanyClient companyClient;

    WorkerIsInCompanyRule(CompanyClient companyClient) {
        this.companyClient = companyClient;
    }

    @Override
    protected void check(Job job, Long workerId) {
        companyClient.findRole(job.getCompanyId(), workerId)
                .filter(role -> role == CompanyRole.WORKER)
                .orElseThrow(() -> new WorkerNotInCompanyException(workerId, job.getCompanyId()));
    }
}
