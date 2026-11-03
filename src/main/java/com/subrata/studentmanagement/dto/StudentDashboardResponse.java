package com.subrata.studentmanagement.dto;

public record StudentDashboardResponse(
        StudentResponseDTO profile,
        FeatureStatus attendance,
        FeatureStatus marks,
        FeatureStatus academicRoutine,
        FeatureStatus performanceReviews
) {
    public record FeatureStatus(
            String status,
            String message
    ) {
    }
}
