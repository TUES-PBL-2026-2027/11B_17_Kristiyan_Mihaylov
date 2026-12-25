package com.trustage.company.exception;

public class CompanyNotApprovedException extends RuntimeException {
    public CompanyNotApprovedException(Long companyId) {
        super("Company " + companyId + " is not approved");
    }
}
