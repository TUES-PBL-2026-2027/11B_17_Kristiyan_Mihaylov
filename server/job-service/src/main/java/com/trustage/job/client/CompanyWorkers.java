package com.trustage.job.client;

import com.trustage.job.entity.enums.ServiceType;

import java.util.List;

public record CompanyWorkers(Long companyId,
                             String companyName,
                             String city,
                             ServiceType serviceType,
                             List<Worker> workers) {
}
