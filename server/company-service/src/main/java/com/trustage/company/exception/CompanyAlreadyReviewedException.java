package com.trustage.company.exception;

public class CompanyAlreadyReviewedException extends RuntimeException {
    public CompanyAlreadyReviewedException(Long companyId) {
        super("Company " + companyId + " has already been reviewed");
    }
}
