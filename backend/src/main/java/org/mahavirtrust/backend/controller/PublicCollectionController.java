package org.mahavirtrust.backend.controller;

import org.mahavirtrust.backend.entity.CollectionProject;
import org.mahavirtrust.backend.entity.StaffQrIdentity;
import org.mahavirtrust.backend.repository.CollectionProjectRepository;
import org.mahavirtrust.backend.service.collection.StaffAndProjectService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/public/collection")
public class PublicCollectionController {

    private final CollectionProjectRepository projectRepository;
    private final StaffAndProjectService staffAndProjectService;

    public PublicCollectionController(
            CollectionProjectRepository projectRepository,
            StaffAndProjectService staffAndProjectService) {
        this.projectRepository = projectRepository;
        this.staffAndProjectService = staffAndProjectService;
    }

    @GetMapping("/projects")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Map<String, Object>>> listPublicActiveProjects() {
        List<Map<String, Object>> result = projectRepository
                .findByStatusAndPublicVisibleTrueOrderByCreatedAtAsc("ACTIVE")
                .stream()
                .map(PublicCollectionController::toPublicProjectDto)
                .toList();
        return ResponseEntity.ok(result);
    }

    @GetMapping("/qr/{token}")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> resolveStaffQr(@PathVariable String token) {
        try {
            StaffQrIdentity qr = staffAndProjectService.validateActiveQrToken(token);
            List<Map<String, Object>> projects = staffAndProjectService
                    .getEligiblePublicProjectsForStaff(qr.getStaff().getId())
                    .stream()
                    .map(PublicCollectionController::toPublicProjectDto)
                    .toList();

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("valid", true);
            response.put("staffCode", qr.getStaff().getStaffCode());
            response.put("staffName", qr.getStaff().getAdminUser().getFullName());
            response.put("designation", qr.getStaff().getDesignation());
            response.put("projects", projects);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                    "valid", false,
                    "error", ex.getMessage()
            ));
        }
    }

    private static Map<String, Object> toPublicProjectDto(CollectionProject p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("projectCode", p.getProjectCode());
        m.put("name", p.getName());
        m.put("description", p.getDescription());
        m.put("objective", p.getObjective());
        m.put("fundingTarget", p.getFundingTarget());
        m.put("programmeCode", p.getProgramme() != null ? p.getProgramme().getCode() : "GENERAL_FUND");
        return m;
    }
}
