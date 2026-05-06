package com.cpt202.backend.shared.service;

import com.cpt202.backend.entity.Project;
import com.cpt202.backend.entity.SystemPolicySettings;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;

@Service
public class SecondRoundPolicyService {

    public boolean isSecondRoundActive(SystemPolicySettings settings, boolean eligibleStudent) {
        if (settings == null || !Boolean.TRUE.equals(settings.getSecondRoundEnabled()) || !eligibleStudent) {
            return false;
        }
        LocalDateTime initializedAt = settings.getSecondRoundInitializedAt();
        return initializedAt != null && !initializedAt.isAfter(LocalDateTime.now());
    }

    public boolean isEligibleSecondRoundProject(Project project) {
        return project != null
            && Boolean.TRUE.equals(project.getSecondRoundRequested())
            && vacancyCount(project) > 0;
    }

    public int vacancyCount(Project project) {
        if (project == null) {
            return 0;
        }
        return Math.max(0, (project.getCapacity() == null ? 0 : project.getCapacity())
            - (project.getCurrentMembers() == null ? 0 : project.getCurrentMembers()));
    }
}
