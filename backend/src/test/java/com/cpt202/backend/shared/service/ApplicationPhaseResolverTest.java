package com.cpt202.backend.shared.service;

import com.cpt202.backend.entity.Application;
import com.cpt202.backend.entity.ApplicationInterview;
import com.cpt202.backend.enums.ApplicationPhase;
import com.cpt202.backend.enums.ApplicationRound;
import com.cpt202.backend.enums.ApplicationStatus;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ApplicationPhaseResolverTest {

    private final ApplicationPhaseResolver resolver = new ApplicationPhaseResolver();

    @Test
    void shouldResolvePendingNormalApplicationsFromInterviewFields() {
        assertThat(resolver.resolve(Application.builder()
            .status(ApplicationStatus.PENDING)
            .build()))
            .isEqualTo(ApplicationPhase.SUBMITTED);

        // Regression coverage for the major Application database redesign.
        assertThat(resolver.resolve(
            Application.builder()
                .status(ApplicationStatus.PENDING)
                .build(),
            ApplicationInterview.builder()
                .interviewSlots(List.of("2026-05-03 10:00:00"))
                .build()
        ))
            .isEqualTo(ApplicationPhase.INTERVIEW_INVITED);

        assertThat(resolver.resolve(
            Application.builder()
                .status(ApplicationStatus.PENDING)
                .build(),
            ApplicationInterview.builder()
                .interviewSlots(List.of("2026-05-03 10:00:00"))
                .interviewAccepted(true)
                .selectedInterviewSlot("2026-05-03 10:00:00")
                .build()
        ))
            .isEqualTo(ApplicationPhase.INTERVIEW_CONFIRMED);

        assertThat(resolver.resolve(
            Application.builder()
                .status(ApplicationStatus.PENDING)
                .build(),
            ApplicationInterview.builder()
                .interviewSlots(List.of("2026-05-03 10:00:00"))
                .interviewAccepted(false)
                .build()
        ))
            .isEqualTo(ApplicationPhase.INTERVIEW_DECLINED);
    }

    @Test
    void shouldResolveSecondRoundPendingApplicationsAsSubmitted() {
        // Regression coverage for the major Application database redesign.
        assertThat(resolver.resolve(
            Application.builder()
                .status(ApplicationStatus.PENDING)
                .applicationRound(ApplicationRound.SECOND_ROUND)
                .build(),
            ApplicationInterview.builder()
                .interviewSlots(List.of("2026-05-03 10:00:00"))
                .build()
        ))
            .isEqualTo(ApplicationPhase.SUBMITTED);
    }

    @Test
    void shouldMapTerminalAndOfferStatusesDirectly() {
        assertThat(resolver.resolve(Application.builder().status(ApplicationStatus.PROVISIONAL_ACCEPTED).build()))
            .isEqualTo(ApplicationPhase.OFFER_SENT);
        assertThat(resolver.resolve(Application.builder().status(ApplicationStatus.ACCEPTED).build()))
            .isEqualTo(ApplicationPhase.ACCEPTED);
        assertThat(resolver.resolve(Application.builder().status(ApplicationStatus.REJECTED).build()))
            .isEqualTo(ApplicationPhase.REJECTED);
        assertThat(resolver.resolve(Application.builder().status(ApplicationStatus.WITHDRAWN).build()))
            .isEqualTo(ApplicationPhase.WITHDRAWN);
    }
}
