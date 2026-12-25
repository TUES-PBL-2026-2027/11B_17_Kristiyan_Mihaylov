package com.trustage.company.exception;

public class CompanyAlreadyExistsException extends RuntimeException {
    public CompanyAlreadyExistsException(String EIK) {
        super("Company with EIK " + EIK + " already exists");
    }
}
