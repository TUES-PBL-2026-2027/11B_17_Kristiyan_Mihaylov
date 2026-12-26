package com.trustage.company.controller;

import com.trustage.company.dto.response.CompanyWorkersResponse;
import com.trustage.company.entity.enums.ServiceType;
import com.trustage.company.service.CompanyWorkerService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/companies")
public class CompanyWorkerController {
    private final CompanyWorkerService companyWorkerService;

    CompanyWorkerController(CompanyWorkerService companyWorkerService) {
        this.companyWorkerService = companyWorkerService;
    }

    @GetMapping("/workers")
    public ResponseEntity<List<CompanyWorkersResponse>> search(@RequestParam ServiceType serviceType,
                                                               @RequestParam(required = false) String city) {
        return ResponseEntity.ok(companyWorkerService.search(serviceType, city));
    }

    @GetMapping("/{companyId}/workers")
    public ResponseEntity<CompanyWorkersResponse> getByCompany(@PathVariable Long companyId) {
        return ResponseEntity.ok(companyWorkerService.getByCompany(companyId));
    }
}
