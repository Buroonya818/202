package com.cpt202.backend.policy;

import com.cpt202.backend.enums.ProjectStatus;
import java.util.List;

public final class ProjectTopicStatePolicy {

    private ProjectTopicStatePolicy() {
    }

    public static boolean canStudentDiscover(ProjectStatus status) {
        return status == ProjectStatus.AVAILABLE;
    }

    public static boolean canStudentApply(ProjectStatus status) {
        return status == ProjectStatus.AVAILABLE;
    }

    public static List<String> allowedStudentActions(ProjectStatus status) {
        if (status == ProjectStatus.AVAILABLE) {
            return List.of("view_details", "submit_request");
        }
        return List.of("view_state");
    }

    public static String statusMessage(ProjectStatus status) {
        return switch (status) {
            case AVAILABLE -> "This project is open for discovery and application.";
            case DRAFT -> "This topic is still being prepared and is not visible to students for application.";
            case CLOSED -> "This topic is no longer accepting applications in the current cycle.";
            case REQUESTED -> "This topic is already in a restricted matching state and is not open to new student requests.";
            case AGREED -> "This topic has already been agreed and is no longer open to new student requests.";
            case ARCHIVED -> "This topic has been archived and is kept only for historical reference.";
            case COMPLETED -> "This project has been completed and is now in the showcase.";
        };
    }

    public static String badgeTone(ProjectStatus status) {
        return switch (status) {
            case AVAILABLE -> "positive";
            case CLOSED, REQUESTED -> "warning";
            case AGREED, COMPLETED -> "info";
            case DRAFT, ARCHIVED -> "muted";
        };
    }
}
