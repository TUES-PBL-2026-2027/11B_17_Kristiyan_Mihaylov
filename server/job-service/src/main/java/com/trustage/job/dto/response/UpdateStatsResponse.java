package com.trustage.job.dto.response;

public record UpdateStatsResponse(Long companyId, Integer onTimePercent, long total) {

    public static UpdateStatsResponse of(Long companyId, long onTime, long late) {
        long total = onTime + late;
        Integer percent = total == 0 ? null : (int) (onTime * 100 / total);
        return new UpdateStatsResponse(companyId, percent, total);
    }
}
