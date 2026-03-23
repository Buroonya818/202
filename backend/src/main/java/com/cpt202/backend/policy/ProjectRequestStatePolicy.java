package com.cpt202.backend.policy;

import com.cpt202.backend.enums.ApplicationStatus;
import java.util.List;

public final class ProjectRequestStatePolicy {

    private ProjectRequestStatePolicy() {
    }

    public static boolean canWithdraw(ApplicationStatus status) {
        return status == ApplicationStatus.PENDING;
    }

    public static List<String> allowedStudentActions(ApplicationStatus status) {
        if (status == ApplicationStatus.PENDING) {
            return List.of("view_details", "withdraw_request");
        }
        return List.of("view_details");
    }

    public static String statusMessage(ApplicationStatus status) {
        return switch (status) {
            case PENDING -> "Your request is pending review. You can still withdraw it before a decision is made.";
            case OFFERED -> "This request has received an offer. Confirm or reject it within the buffer period.";
            case ACCEPTED -> "This request has been accepted. New requests are blocked while this acceptance is active.";
            case REJECTED -> "This request was not accepted. You may continue exploring other available topics.";
            case WITHDRAWN -> "This request was withdrawn and remains visible for audit and comparison.";
            case WAITLISTED -> "This request is on the waiting list. You may still receive a follow-up offer.";
            case INTERVIEW_INVITED -> "The supervisor has invited you to choose an interview slot.";
            case INTERVIEW_ACCEPTED -> "You have confirmed an interview slot and the supervisor can proceed with the next decision.";
            case INTERVIEW_DECLINED -> "You declined the interview invitation for this request.";
            case INVALIDATED -> "This request was invalidated because another project was confirmed.";
        };
    }

    public static String badgeTone(ApplicationStatus status) {
        return switch (status) {
            case PENDING -> "warning";
            case OFFERED, INTERVIEW_ACCEPTED, WAITLISTED, INTERVIEW_INVITED -> "info";
            case ACCEPTED -> "positive";
            case REJECTED, INTERVIEW_DECLINED -> "danger";
            case WITHDRAWN, INVALIDATED -> "muted";
        };
    }
}
