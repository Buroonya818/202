package com.cpt202.backend.dto.module4;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ProjectTopicSearchResponse {

    private List<ProjectTopicSummaryResponse> items;
    private ProjectSearchCriteriaResponse criteria;
    private ProjectSearchFacetsResponse facets;
    private long totalItems;
    private int totalPages;
    private boolean hasNext;
    private boolean hasPrevious;
}
