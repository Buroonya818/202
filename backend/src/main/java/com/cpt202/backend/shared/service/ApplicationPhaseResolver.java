package com.cpt202.backend.shared.service;

import com.cpt202.backend.entity.Application;
import com.cpt202.backend.enums.ApplicationPhase;
import com.cpt202.backend.enums.ApplicationRound;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ApplicationPhaseResolver {

    public ApplicationPhase resolve(Application application) {
        if (application == null || application.getStatus() == null) {
            return ApplicationPhase.SUBMITTED;
        }

        return switch (application.getStatus()) {
            case WITHDRAWN -> ApplicationPhase.WITHDRAWN;
            case REJECTED -> ApplicationPhase.REJECTED;
            case ACCEPTED -> ApplicationPhase.ACCEPTED;
            case PROVISIONAL_ACCEPTED -> ApplicationPhase.OFFER_SENT;
            case PENDING -> resolvePending(application);
        };
    }

    private ApplicationPhase resolvePending(Application application) {
        if (application.getApplicationRound() == ApplicationRound.SECOND_ROUND) {
            return ApplicationPhase.SUBMITTED;
        }
        List<String> interviewSlots = application.getInterviewSlots();
        if (interviewSlots == null || interviewSlots.isEmpty()) {
            return ApplicationPhase.SUBMITTED;
        }
        if (Boolean.TRUE.equals(application.getInterviewAccepted())) {
            return ApplicationPhase.INTERVIEW_CONFIRMED;
        }
        if (Boolean.FALSE.equals(application.getInterviewAccepted())) {
            return ApplicationPhase.INTERVIEW_DECLINED;
        }
        return ApplicationPhase.INTERVIEW_INVITED;
    }
}
