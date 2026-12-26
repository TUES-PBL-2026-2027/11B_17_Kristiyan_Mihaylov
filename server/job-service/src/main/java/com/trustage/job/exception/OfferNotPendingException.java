package com.trustage.job.exception;

public class OfferNotPendingException extends RuntimeException {
    public OfferNotPendingException(Long offerId) {
        super("Offer " + offerId + " is not pending");
    }
}
