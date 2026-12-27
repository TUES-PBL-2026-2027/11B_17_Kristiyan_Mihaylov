package com.trustage.job.exception;

public class PhotoNotFoundException extends RuntimeException {
    public PhotoNotFoundException(Long photoId) {
        super("Photo " + photoId + " was not found");
    }
}
