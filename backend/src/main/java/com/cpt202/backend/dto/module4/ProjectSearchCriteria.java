package com.cpt202.backend.dto.module4;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ProjectSearchCriteria {

    private String keyword;
    private String topicArea;
    private String department;
    private List<String> tags;
    private String sortBy;
    private String sortDirection;
    private Integer page;
    private Integer pageSize;
}
