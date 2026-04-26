package com.cpt202.backend.dto.flow;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShowcaseDashboardResponse {
    private List<Integer> availableYears;
    private List<ProjectCard> projects;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProjectCard {
        private String projectCode;
        private String title;
        private String summary;
        private String department;
        private String supervisor;
        private List<String> tags;
        private List<String> team;
        private Integer year;
        private Integer likes;
        private Boolean liked;
        private Boolean isExcellent;
        private String cover;
    }
}
