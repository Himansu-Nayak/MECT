package org.mahavirtrust.backend.repository;

import org.mahavirtrust.backend.entity.WorkforceNotification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WorkforceNotificationRepository extends JpaRepository<WorkforceNotification, Long> {
    List<WorkforceNotification> findTop50ByRecipientUsernameOrderByCreatedAtDesc(String recipientUsername);
    long countByRecipientUsernameAndReadFalse(String recipientUsername);
}
