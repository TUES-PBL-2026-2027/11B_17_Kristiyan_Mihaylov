package com.trustage.job.storage;

import org.springframework.core.io.Resource;

public record PhotoFile(Resource content, String contentType) {
}
