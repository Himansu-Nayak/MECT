package org.mahavirtrust.backend.service.collection;

import org.mahavirtrust.backend.entity.AdminUser;
import org.mahavirtrust.backend.entity.Role;
import org.mahavirtrust.backend.entity.WorkforceNotification;
import org.mahavirtrust.backend.repository.AdminUserRepository;
import org.mahavirtrust.backend.repository.WorkforceNotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class WorkforceNotificationService {

    private final WorkforceNotificationRepository notificationRepository;
    private final AdminUserRepository adminUserRepository;

    public WorkforceNotificationService(
            WorkforceNotificationRepository notificationRepository,
            AdminUserRepository adminUserRepository) {
        this.notificationRepository = notificationRepository;
        this.adminUserRepository = adminUserRepository;
    }

    @Transactional
    public void notifyUser(
            String recipientUsername,
            String recipientRole,
            String eventType,
            String title,
            String message,
            String resourceType,
            String resourceRef) {
        if (recipientUsername == null || recipientUsername.isBlank()) {
            return;
        }
        WorkforceNotification n = new WorkforceNotification();
        n.setRecipientUsername(recipientUsername.trim());
        n.setRecipientRole(recipientRole);
        n.setEventType(eventType);
        n.setTitle(title);
        n.setMessage(message);
        n.setResourceType(resourceType);
        n.setResourceRef(resourceRef);
        notificationRepository.save(n);
    }

    @Transactional
    public void notifyFinanceAndAdmins(
            String excludeUsername,
            String eventType,
            String title,
            String message,
            String resourceType,
            String resourceRef) {
        List<AdminUser> reviewers = adminUserRepository.findAll().stream()
                .filter(AdminUser::isEnabled)
                .filter(u -> u.getRole() == Role.ROLE_SUPER_ADMIN
                        || u.getRole() == Role.ROLE_ADMIN
                        || u.getRole() == Role.ROLE_FINANCE_OFFICER)
                .filter(u -> excludeUsername == null || !u.getUsername().equalsIgnoreCase(excludeUsername))
                .toList();
        for (AdminUser u : reviewers) {
            notifyUser(u.getUsername(), u.getRole().name(), eventType, title, message, resourceType, resourceRef);
        }
    }

    @Transactional(readOnly = true)
    public List<WorkforceNotification> listForUser(String username) {
        return notificationRepository.findTop50ByRecipientUsernameOrderByCreatedAtDesc(username);
    }

    @Transactional(readOnly = true)
    public long unreadCountForUser(String username) {
        return notificationRepository.countByRecipientUsernameAndReadFalse(username);
    }

    @Transactional
    public WorkforceNotification markRead(Long notificationId, String username) {
        WorkforceNotification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found."));
        if (!n.getRecipientUsername().equalsIgnoreCase(username)) {
            throw new org.springframework.security.access.AccessDeniedException("Cannot access another user's notification.");
        }
        n.setRead(true);
        return notificationRepository.save(n);
    }

    @Transactional
    public void markAllRead(String username) {
        List<WorkforceNotification> list = notificationRepository.findTop50ByRecipientUsernameOrderByCreatedAtDesc(username);
        list.stream().filter(n -> !n.isRead()).forEach(n -> n.setRead(true));
        notificationRepository.saveAll(list);
    }
}
