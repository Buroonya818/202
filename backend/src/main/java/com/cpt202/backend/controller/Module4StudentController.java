package com.cpt202.backend.controller;

import com.cpt202.backend.dto.module4.CreateProjectRequestRequest;
import com.cpt202.backend.dto.module4.ProjectRequestResponse;
import com.cpt202.backend.dto.module4.ProjectSearchCriteria;
import com.cpt202.backend.dto.module4.ProjectTopicDetailResponse;
import com.cpt202.backend.dto.module4.ProjectTopicSearchResponse;
import com.cpt202.backend.service.Module4StudentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/module4/student")
public class Module4StudentController {

    private final Module4StudentService module4StudentService;

    public Module4StudentController(Module4StudentService module4StudentService) {
        this.module4StudentService = module4StudentService;
    }

    @GetMapping("/projects")
    public ResponseEntity<ProjectTopicSearchResponse> browseProjects(
        @ModelAttribute ProjectSearchCriteria criteria,
        @RequestParam(name = "size", required = false) Integer legacySize,
        @RequestParam(name = "sortDir", required = false) String legacySortDir,
        HttpServletRequest request
    ) {
        if (criteria.getPageSize() == null && legacySize != null) {
            criteria.setPageSize(legacySize);
        }
        if (criteria.getSortDirection() == null && legacySortDir != null) {
            criteria.setSortDirection(legacySortDir);
        }
        return ResponseEntity.ok(module4StudentService.browseProjects(criteria, request));
    }

    @GetMapping("/projects/{projectId}")
    public ResponseEntity<ProjectTopicDetailResponse> getProjectDetail(
        @PathVariable String projectId,
        HttpServletRequest request
    ) {
        return ResponseEntity.ok(module4StudentService.getProjectDetail(projectId, request));
    }

    @PostMapping("/requests")
    public ResponseEntity<ProjectRequestResponse> createRequest(
        @Valid @RequestBody CreateProjectRequestRequest createRequest,
        HttpServletRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(module4StudentService.createRequest(createRequest, request));
    }

    @GetMapping("/requests/me")
    public ResponseEntity<List<ProjectRequestResponse>> getMyRequests(HttpServletRequest request) {
        return ResponseEntity.ok(module4StudentService.getMyRequests(request));
    }

    @PatchMapping("/requests/{requestId}/withdraw")
    public ResponseEntity<ProjectRequestResponse> withdrawRequest(
        @PathVariable Long requestId,
        HttpServletRequest request
    ) {
        return ResponseEntity.ok(module4StudentService.withdrawRequest(requestId, request));
    }
}
