package com.cpt202.backend.dto.module4;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ProjectSearchFacetsResponse {

    private List<String> topicAreas;
    private List<String> departments;
    private List<String> tags;
    private List<String> supportedSortBy;
}
