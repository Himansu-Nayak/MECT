package org.mahavirtrust.backend.service.collection;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import org.mahavirtrust.backend.entity.*;
import org.mahavirtrust.backend.repository.*;
import org.mahavirtrust.backend.service.AuditLogService;
import org.mahavirtrust.backend.util.HmacCryptoUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

@Service
public class StaffAndProjectService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Set<String> VALID_PROJECT_STATUSES = Set.of(
            "DRAFT", "PENDING_APPROVAL", "ACTIVE", "PAUSED", "CLOSED", "ARCHIVED"
    );
    private static final Set<String> VALID_STAFF_STATUSES = Set.of("ACTIVE", "SUSPENDED", "TERMINATED");

    private final AdminUserRepository adminUserRepository;
    private final StaffProfileRepository staffProfileRepository;
    private final CollectionProjectRepository projectRepository;
    private final ProjectAssignmentRepository assignmentRepository;
    private final StaffQrIdentityRepository qrRepository;
    private final DonationProgrammeRepository programmeRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;
    private final JdbcTemplate jdbcTemplate;
    private final String publicBaseUrl;

    public StaffAndProjectService(
            AdminUserRepository adminUserRepository,
            StaffProfileRepository staffProfileRepository,
            CollectionProjectRepository projectRepository,
            ProjectAssignmentRepository assignmentRepository,
            StaffQrIdentityRepository qrRepository,
            DonationProgrammeRepository programmeRepository,
            PasswordEncoder passwordEncoder,
            AuditLogService auditLogService,
            JdbcTemplate jdbcTemplate,
            @Value("${app.resend.public-base-url:https://mect.org.in}") String publicBaseUrl) {
        this.adminUserRepository = adminUserRepository;
        this.staffProfileRepository = staffProfileRepository;
        this.projectRepository = projectRepository;
        this.assignmentRepository = assignmentRepository;
        this.qrRepository = qrRepository;
        this.programmeRepository = programmeRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
        this.jdbcTemplate = jdbcTemplate;
        this.publicBaseUrl = publicBaseUrl != null ? publicBaseUrl.replaceAll("/+$", "") : "https://mect.org.in";
    }

    @Transactional
    public StaffProfile registerStaff(
            String username,
            String email,
            String rawPassword,
            String fullName,
            String designation,
            String phone,
            String branchName,
            LocalDate joiningDate,
            String actorUsername,
            String ipAddress) {

        String cleanUsername = username.trim().toLowerCase(Locale.ROOT);
        String cleanEmail = email.trim().toLowerCase(Locale.ROOT);
        if (adminUserRepository.findByUsername(cleanUsername).isPresent()) {
            throw new IllegalArgumentException("Username already exists: " + cleanUsername);
        }
        if (adminUserRepository.existsByEmail(cleanEmail)) {
            throw new IllegalArgumentException("Email already exists: " + cleanEmail);
        }

        AdminUser user = new AdminUser(
                cleanUsername,
                cleanEmail,
                passwordEncoder.encode(rawPassword),
                fullName.trim(),
                Role.ROLE_COLLECTION_STAFF
        );
        AdminUser savedUser = adminUserRepository.save(user);

        StaffProfile profile = new StaffProfile();
        profile.setAdminUser(savedUser);
        profile.setStaffCode(generateNextStaffCode());
        profile.setDesignation(designation.trim());
        profile.setPhone(phone != null ? phone.trim() : null);
        profile.setBranchName(branchName != null ? branchName.trim() : null);
        profile.setJoiningDate(joiningDate != null ? joiningDate : LocalDate.now());
        profile.setStatus("ACTIVE");
        StaffProfile savedProfile = staffProfileRepository.save(profile);

        issueNewQrIdentity(savedProfile, actorUsername);

        auditLogService.record(actorUsername, "STAFF_REGISTERED", "STAFF_PROFILE",
                savedProfile.getStaffCode(), ipAddress,
                "Registered staff " + savedProfile.getStaffCode() + " (" + cleanUsername + ")");
        return savedProfile;
    }

    @Transactional
    public StaffProfile updateStaffStatus(Long staffId, String newStatus, String actorUsername, String ipAddress) {
        String normalized = newStatus != null ? newStatus.trim().toUpperCase(Locale.ROOT) : "";
        if (!VALID_STAFF_STATUSES.contains(normalized)) {
            throw new IllegalArgumentException("Invalid staff status: " + newStatus);
        }
        StaffProfile staff = staffProfileRepository.findById(staffId)
                .orElseThrow(() -> new IllegalArgumentException("Staff profile not found"));
        staff.setStatus(normalized);
        AdminUser user = staff.getAdminUser();
        user.setStatus("ACTIVE".equals(normalized) ? AccountStatus.ACTIVE : AccountStatus.SUSPENDED);
        adminUserRepository.save(user);
        StaffProfile saved = staffProfileRepository.save(staff);

        if (!"ACTIVE".equals(normalized)) {
            qrRepository.findByStaff_IdAndActiveTrue(staff.getId()).ifPresent(qr -> {
                qr.setActive(false);
                qr.setRevokedAt(Instant.now());
                qr.setRevokedBy(actorUsername);
                qr.setRevocationReason("Staff status changed to " + normalized);
                qrRepository.save(qr);
            });
        }

        auditLogService.record(actorUsername, "STAFF_STATUS_UPDATED", "STAFF_PROFILE",
                saved.getStaffCode(), ipAddress, "Status changed to " + normalized);
        return saved;
    }

    @Transactional
    public StaffQrIdentity regenerateStaffQr(Long staffId, String reason, String actorUsername, String ipAddress) {
        StaffProfile staff = staffProfileRepository.findById(staffId)
                .orElseThrow(() -> new IllegalArgumentException("Staff profile not found"));
        if (!"ACTIVE".equals(staff.getStatus())) {
            throw new IllegalStateException("Cannot issue QR for inactive/suspended staff.");
        }
        qrRepository.findByStaff_IdAndActiveTrue(staff.getId()).ifPresent(existing -> {
            existing.setActive(false);
            existing.setRevokedAt(Instant.now());
            existing.setRevokedBy(actorUsername);
            existing.setRevocationReason(reason != null && !reason.isBlank() ? reason.trim() : "Regenerated by admin");
            qrRepository.saveAndFlush(existing);
        });
        StaffQrIdentity issued = issueNewQrIdentity(staff, actorUsername);
        auditLogService.record(actorUsername, "STAFF_QR_REGENERATED", "STAFF_QR",
                staff.getStaffCode(), ipAddress, "Issued new active QR identity");
        return issued;
    }

    @Transactional
    public void revokeStaffQr(Long staffId, String reason, String actorUsername, String ipAddress) {
        StaffProfile staff = staffProfileRepository.findById(staffId)
                .orElseThrow(() -> new IllegalArgumentException("Staff profile not found"));
        StaffQrIdentity qr = qrRepository.findByStaff_IdAndActiveTrue(staff.getId())
                .orElseThrow(() -> new IllegalStateException("No active QR identity found for staff."));
        qr.setActive(false);
        qr.setRevokedAt(Instant.now());
        qr.setRevokedBy(actorUsername);
        qr.setRevocationReason(reason != null && !reason.isBlank() ? reason.trim() : "Revoked by admin");
        qrRepository.save(qr);
        auditLogService.record(actorUsername, "STAFF_QR_REVOKED", "STAFF_QR",
                staff.getStaffCode(), ipAddress, "Revoked active QR identity");
    }

    public StaffQrIdentity validateActiveQrToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new IllegalArgumentException("Missing staff QR token.");
        }
        String hash = HmacCryptoUtil.sha256Hex(rawToken.trim());
        StaffQrIdentity qr = qrRepository.findByTokenHash(hash)
                .orElseThrow(() -> new IllegalArgumentException("Invalid or unrecognized staff QR identity."));
        if (!qr.isActive() || qr.getRevokedAt() != null) {
            throw new IllegalStateException("This staff QR identity has been revoked or expired.");
        }
        if (!"ACTIVE".equals(qr.getStaff().getStatus())) {
            throw new IllegalStateException("Associated staff account is not active.");
        }
        return qr;
    }

    public String buildQrDonationUrl(StaffQrIdentity qr) {
        return publicBaseUrl + "/donate?staff_qr=" + qr.getPublicToken();
    }

    public byte[] generateQrPng(String content, int sizePx) {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx);
            BufferedImage image = new BufferedImage(sizePx, sizePx, BufferedImage.TYPE_INT_RGB);
            for (int x = 0; x < sizePx; x++) {
                for (int y = 0; y < sizePx; y++) {
                    image.setRGB(x, y, matrix.get(x, y) ? 0xFF1B4332 : 0xFFFFFFFF);
                }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "PNG", out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to render QR PNG", ex);
        }
    }

    @Transactional
    public CollectionProject createProject(
            String name,
            String description,
            String objective,
            BigDecimal fundingTarget,
            LocalDate startDate,
            LocalDate endDate,
            Long managerStaffId,
            String programmeCode,
            String initialStatus,
            boolean publicVisible,
            String actorUsername,
            String ipAddress) {

        String status = initialStatus != null ? initialStatus.trim().toUpperCase(Locale.ROOT) : "DRAFT";
        if (!VALID_PROJECT_STATUSES.contains(status)) {
            throw new IllegalArgumentException("Invalid project status: " + initialStatus);
        }

        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("Expected completion date cannot be before start date.");
        }
        if (fundingTarget != null && fundingTarget.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Funding target must be greater than zero.");
        }

        CollectionProject project = new CollectionProject();
        project.setProjectCode(generateNextProjectCode());
        project.setName(name.trim());
        project.setDescription(description);
        project.setObjective(objective);
        project.setFundingTarget(fundingTarget);
        project.setStartDate(startDate);
        project.setEndDate(endDate);
        project.setStatus(status);
        project.setPublicVisible(publicVisible);

        if (managerStaffId != null) {
            StaffProfile manager = staffProfileRepository.findById(managerStaffId)
                    .orElseThrow(() -> new IllegalArgumentException("Manager staff profile not found"));
            project.setManagerStaff(manager);
        }
        if (programmeCode != null && !programmeCode.isBlank()) {
            DonationProgramme prog = programmeRepository.findByCode(programmeCode.trim().toUpperCase(Locale.ROOT))
                    .orElseThrow(() -> new IllegalArgumentException("Donation programme not found: " + programmeCode));
            project.setProgramme(prog);
        }

        CollectionProject saved = projectRepository.save(project);
        auditLogService.record(actorUsername, "PROJECT_CREATED", "COLLECTION_PROJECT",
                saved.getProjectCode(), ipAddress, "Created project " + saved.getName() + " [" + status + "]");
        return saved;
    }

    @Transactional
    public CollectionProject updateProject(
            Long projectId,
            String name,
            String description,
            String objective,
            BigDecimal fundingTarget,
            LocalDate startDate,
            LocalDate endDate,
            Long managerStaffId,
            String programmeCode,
            Boolean publicVisible,
            String actorUsername,
            String ipAddress) {
        CollectionProject project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("Expected completion date cannot be before start date.");
        }
        if (fundingTarget != null && fundingTarget.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Funding target must be greater than zero.");
        }
        if (name != null && !name.isBlank()) {
            project.setName(name.trim());
        }
        if (description != null) {
            project.setDescription(description.trim());
        }
        if (objective != null) {
            project.setObjective(objective.trim());
        }
        project.setFundingTarget(fundingTarget);
        project.setStartDate(startDate);
        project.setEndDate(endDate);
        if (publicVisible != null) {
            project.setPublicVisible(publicVisible);
        }
        if (managerStaffId != null) {
            StaffProfile manager = staffProfileRepository.findById(managerStaffId)
                    .orElseThrow(() -> new IllegalArgumentException("Manager staff profile not found"));
            project.setManagerStaff(manager);
        } else {
            project.setManagerStaff(null);
        }
        if (programmeCode != null && !programmeCode.isBlank()) {
            DonationProgramme prog = programmeRepository.findByCode(programmeCode.trim().toUpperCase(Locale.ROOT))
                    .orElseThrow(() -> new IllegalArgumentException("Donation programme not found: " + programmeCode));
            project.setProgramme(prog);
        }
        CollectionProject saved = projectRepository.save(project);
        auditLogService.record(actorUsername, "PROJECT_UPDATED", "COLLECTION_PROJECT",
                saved.getProjectCode(), ipAddress, "Updated project " + saved.getName());
        return saved;
    }

    @Transactional
    public CollectionProject updateProjectStatus(Long projectId, String newStatus, String actorUsername, String ipAddress) {
        String normalized = newStatus != null ? newStatus.trim().toUpperCase(Locale.ROOT) : "";
        if (!VALID_PROJECT_STATUSES.contains(normalized)) {
            throw new IllegalArgumentException("Invalid project status: " + newStatus);
        }
        CollectionProject project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        String current = project.getStatus();
        if ("ARCHIVED".equals(current) && !"ARCHIVED".equals(normalized)) {
            throw new IllegalStateException("Archived projects cannot be reactivated.");
        }
        if ("ACTIVE".equals(normalized) && (project.getName() == null || project.getName().isBlank())) {
            throw new IllegalStateException("Project name is required before activation.");
        }
        project.setStatus(normalized);
        CollectionProject saved = projectRepository.save(project);
        auditLogService.record(actorUsername, "PROJECT_STATUS_UPDATED", "COLLECTION_PROJECT",
                saved.getProjectCode(), ipAddress, "Status changed " + current + " -> " + normalized);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<CollectionProject> getEligiblePublicProjectsForStaff(Long staffId) {
        return assignmentRepository.findByStaff_IdAndActiveTrue(staffId).stream()
                .map(ProjectAssignment::getProject)
                .filter(p -> "ACTIVE".equals(p.getStatus()) && p.isPublicVisible())
                .sorted(Comparator.comparing(CollectionProject::getCreatedAt))
                .toList();
    }

    public void validateStaffAssignedToProject(StaffProfile staff, CollectionProject project) {
        boolean assigned = assignmentRepository.findByProject_IdAndStaff_Id(project.getId(), staff.getId())
                .map(ProjectAssignment::isActive)
                .orElse(false);
        if (!assigned) {
            throw new IllegalArgumentException("Staff member " + staff.getStaffCode()
                    + " is not assigned to project " + project.getProjectCode());
        }
    }

    @Transactional
    public ProjectAssignment assignStaffToProject(Long projectId, Long staffId, String actorUsername, String ipAddress) {
        CollectionProject project = projectRepository.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        StaffProfile staff = staffProfileRepository.findById(staffId)
                .orElseThrow(() -> new IllegalArgumentException("Staff profile not found"));

        ProjectAssignment assignment = assignmentRepository.findByProject_IdAndStaff_Id(projectId, staffId)
                .orElseGet(ProjectAssignment::new);
        assignment.setProject(project);
        assignment.setStaff(staff);
        assignment.setAssignedBy(actorUsername);
        assignment.setActive(true);
        ProjectAssignment saved = assignmentRepository.save(assignment);

        auditLogService.record(actorUsername, "STAFF_ASSIGNED_TO_PROJECT", "PROJECT_ASSIGNMENT",
                project.getProjectCode() + ":" + staff.getStaffCode(), ipAddress,
                "Assigned " + staff.getStaffCode() + " to " + project.getProjectCode());
        return saved;
    }

    @Transactional
    public void unassignStaffFromProject(Long projectId, Long staffId, String actorUsername, String ipAddress) {
        ProjectAssignment assignment = assignmentRepository.findByProject_IdAndStaff_Id(projectId, staffId)
                .orElseThrow(() -> new IllegalArgumentException("Assignment not found"));
        assignment.setActive(false);
        assignmentRepository.save(assignment);
        auditLogService.record(actorUsername, "STAFF_UNASSIGNED_FROM_PROJECT", "PROJECT_ASSIGNMENT",
                projectId + ":" + staffId, ipAddress, "Deactivated project assignment");
    }

    private StaffQrIdentity issueNewQrIdentity(StaffProfile staff, String actorUsername) {
        byte[] randomBytes = new byte[24];
        SECURE_RANDOM.nextBytes(randomBytes);
        String publicToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        StaffQrIdentity qr = new StaffQrIdentity();
        qr.setStaff(staff);
        qr.setPublicToken(publicToken);
        qr.setTokenHash(HmacCryptoUtil.sha256Hex(publicToken));
        qr.setActive(true);
        qr.setIssuedBy(actorUsername);
        return qrRepository.save(qr);
    }

    private String generateNextStaffCode() {
        Long seqVal = jdbcTemplate.queryForObject("SELECT NEXTVAL('staff_code_seq')", Long.class);
        long next = seqVal != null ? seqVal : (staffProfileRepository.count() + 1);
        String candidate = String.format("MECT-ST-%05d", next);
        while (staffProfileRepository.findByStaffCode(candidate).isPresent()) {
            Long retrySeq = jdbcTemplate.queryForObject("SELECT NEXTVAL('staff_code_seq')", Long.class);
            next = retrySeq != null ? retrySeq : (next + 1);
            candidate = String.format("MECT-ST-%05d", next);
        }
        return candidate;
    }

    private String generateNextProjectCode() {
        Long seqVal = jdbcTemplate.queryForObject("SELECT NEXTVAL('project_code_seq')", Long.class);
        long next = seqVal != null ? seqVal : (projectRepository.count() + 1);
        String candidate = String.format("MECT-PRJ-%05d", next);
        while (projectRepository.findByProjectCode(candidate).isPresent()) {
            Long retrySeq = jdbcTemplate.queryForObject("SELECT NEXTVAL('project_code_seq')", Long.class);
            next = retrySeq != null ? retrySeq : (next + 1);
            candidate = String.format("MECT-PRJ-%05d", next);
        }
        return candidate;
    }
}
