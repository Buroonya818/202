package com.cpt202.backend.dto.module4;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ProjectSearchCriteriaResponse {

    private String keyword;
    private String topicArea;
    private String department;
    private List<String> tags;
    private String sortBy;
    private String sortDirection;
    private int page;
    private int pageSize;
}
