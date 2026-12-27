package org.mahavirtrust.backend.service.collection;

import org.mahavirtrust.backend.entity.ExpenseAttachment;
import org.mahavirtrust.backend.entity.ProjectExpense;
import org.mahavirtrust.backend.entity.StaffProfile;
import org.mahavirtrust.backend.repository.ExpenseAttachmentRepository;
import org.mahavirtrust.backend.repository.ProjectExpenseRepository;
import org.mahavirtrust.backend.repository.StaffProfileRepository;
import org.mahavirtrust.backend.service.AuditLogService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class ExpenseAttachmentService {

    private static final long MAX_FILE_BYTES = 5L * 1024L * 1024L; // 5 MB
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "application/pdf",
            "image/png",
            "image/jpeg",
            "image/webp"
    );
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "png", "jpg", "jpeg", "webp");

    private final ExpenseAttachmentRepository attachmentRepository;
    private final ProjectExpenseRepository expenseRepository;
    private final StaffProfileRepository staffRepository;
    private final AuditLogService auditLogService;
    private final Path storageRoot;

    public ExpenseAttachmentService(
            ExpenseAttachmentRepository attachmentRepository,
            ProjectExpenseRepository expenseRepository,
            StaffProfileRepository staffRepository,
            AuditLogService auditLogService,
            @Value("${app.storage.expense-docs-dir:uploads/expense-docs}") String storageDir) {
        this.attachmentRepository = attachmentRepository;
        this.expenseRepository = expenseRepository;
        this.staffRepository = staffRepository;
        this.auditLogService = auditLogService;
        this.storageRoot = Paths.get(storageDir).toAbsolutePath().normalize();
    }

    @Transactional
    public ExpenseAttachment uploadAttachment(
            Long expenseId,
            MultipartFile file,
            String uploaderUsername,
            boolean isAdminOrFinance,
            String ipAddress) {
        ProjectExpense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new IllegalArgumentException("Expense not found."));

        if (!isAdminOrFinance) {
            StaffProfile staff = staffRepository.findByAdminUser_Username(uploaderUsername)
                    .orElseThrow(() -> new AccessDeniedException("Staff profile not found."));
            if (expense.getStaff() == null || !expense.getStaff().getId().equals(staff.getId())) {
                throw new AccessDeniedException("Cannot upload attachments to another staff member's expense.");
            }
            if (!Set.of("DRAFT", "PENDING_APPROVAL", "NEEDS_INFORMATION").contains(expense.getStatus())) {
                throw new IllegalStateException("Cannot attach documents to a processed expense.");
            }
        }

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file is empty.");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new IllegalArgumentException("File exceeds maximum allowed size of 5 MB.");
        }
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_MIME_TYPES.contains(contentType)) {
            throw new IllegalArgumentException("Unsupported file MIME type. Allowed: PDF, PNG, JPEG, WEBP.");
        }
        String original = file.getOriginalFilename() != null ? Paths.get(file.getOriginalFilename()).getFileName().toString() : "document";
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new IllegalArgumentException("Unsupported file extension. Allowed: pdf, png, jpg, jpeg, webp.");
        }

        String storedName = UUID.randomUUID() + "." + ext;
        try {
            Files.createDirectories(storageRoot);
            Path target = storageRoot.resolve(storedName).normalize();
            if (!target.startsWith(storageRoot)) {
                throw new SecurityException("Invalid storage path.");
            }
            Files.write(target, file.getBytes());
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store expense attachment safely.", ex);
        }

        ExpenseAttachment att = new ExpenseAttachment();
        att.setExpense(expense);
        att.setOriginalFilename(original);
        att.setStoredFilename(storedName);
        att.setContentType(contentType);
        att.setFileSize(file.getSize());
        att.setUploadedBy(uploaderUsername);
        ExpenseAttachment saved = attachmentRepository.save(att);

        if (expense.getSupportingDocRef() == null || expense.getSupportingDocRef().isBlank()) {
            expense.setSupportingDocRef(original);
            expenseRepository.save(expense);
        }

        auditLogService.record(uploaderUsername, "EXPENSE_ATTACHMENT_UPLOADED", "PROJECT_EXPENSE",
                expense.getExpenseReference(), ipAddress, "Uploaded " + original + " (" + file.getSize() + " bytes)");
        return saved;
    }

    @Transactional(readOnly = true)
    public LoadedAttachment loadAuthorizedAttachment(
            Long expenseId,
            Long attachmentId,
            String requesterUsername,
            boolean isAdminOrFinance) {
        ProjectExpense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new IllegalArgumentException("Expense not found."));
        if (!isAdminOrFinance) {
            StaffProfile staff = staffRepository.findByAdminUser_Username(requesterUsername)
                    .orElseThrow(() -> new AccessDeniedException("Staff profile not found."));
            if (expense.getStaff() == null || !expense.getStaff().getId().equals(staff.getId())) {
                throw new AccessDeniedException("You are not authorized to access this expense attachment.");
            }
        }
        ExpenseAttachment att = attachmentRepository.findByIdAndExpense_Id(attachmentId, expenseId)
                .orElseThrow(() -> new IllegalArgumentException("Attachment not found."));
        Path target = storageRoot.resolve(att.getStoredFilename()).normalize();
        if (!target.startsWith(storageRoot) || !Files.exists(target)) {
            throw new IllegalStateException("Attachment file missing on storage.");
        }
        try {
            return new LoadedAttachment(att, Files.readAllBytes(target));
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read attachment file.", ex);
        }
    }

    public record LoadedAttachment(ExpenseAttachment metadata, byte[] bytes) {}
}
