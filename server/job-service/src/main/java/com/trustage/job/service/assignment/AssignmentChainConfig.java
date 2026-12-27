package com.trustage.job.service.assignment;

import com.trustage.job.client.CompanyClient;
import com.trustage.job.repository.JobAssignmentRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AssignmentChainConfig {

    @Bean
    AssignmentRule assignmentChain(JobAssignmentRepository jobAssignmentRepository, CompanyClient companyClient) {
        AssignmentRule first = new JobIsActiveRule();
        first.then(new WorkerIsNotAssignedRule(jobAssignmentRepository))
                .then(new WorkerIsInCompanyRule(companyClient));
        return first;
    }
}
