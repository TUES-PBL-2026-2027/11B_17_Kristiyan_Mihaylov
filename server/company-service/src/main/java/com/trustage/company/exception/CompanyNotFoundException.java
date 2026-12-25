package com.trustage.company.exception;

public class CompanyNotFoundException extends RuntimeException {
    public CompanyNotFoundException(Long companyId) {
        super("Company " + companyId + " was not found");
    }
}
