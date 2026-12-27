package org.mahavirtrust.backend.repository;

import org.mahavirtrust.backend.entity.CashHandoverItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CashHandoverItemRepository extends JpaRepository<CashHandoverItem, Long> {
    List<CashHandoverItem> findByHandover_Id(Long handoverId);
    boolean existsByCashCollection_Id(Long cashCollectionId);
}
