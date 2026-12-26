package com.trustage.job.exception;

public class OfferNotFoundException extends RuntimeException {
    public OfferNotFoundException(Long offerId) {
        super("Offer " + offerId + " was not found");
    }
}
