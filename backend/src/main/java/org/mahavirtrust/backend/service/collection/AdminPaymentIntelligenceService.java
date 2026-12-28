package org.mahavirtrust.backend.service.collection;

import org.mahavirtrust.backend.entity.Donation;
import org.mahavirtrust.backend.entity.Payment;
import org.mahavirtrust.backend.exception.ResourceNotFoundException;
import org.mahavirtrust.backend.repository.DonationRepository;
import org.mahavirtrust.backend.repository.PaymentRepository;
import org.mahavirtrust.backend.service.AuditLogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

@Service
public class AdminPaymentIntelligenceService {

    private final DonationRepository donationRepository;
    private final PaymentRepository paymentRepository;
    private final AuditLogService auditLogService;

    public AdminPaymentIntelligenceService(
            DonationRepository donationRepository,
            PaymentRepository paymentRepository,
            AuditLogService auditLogService) {
        this.donationRepository = donationRepository;
        this.paymentRepository = paymentRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listPaymentIntelligence(
            String donationReference,
            String payerUpiId,
            String staffCode,
            String projectCode,
            String status,
            LocalDate dateFrom,
            LocalDate dateTo,
            String adminActor,
            String clientIp) {
        if (payerUpiId != null && !payerUpiId.isBlank()) {
            auditLogService.record(
                    adminActor,
                    "ADMIN_UPI_SEARCH",
                    "PAYMENT_INTELLIGENCE",
                    payerUpiId.trim(),
                    clientIp,
                    "Admin searched payment intelligence by payer UPI ID");
        }

        List<Donation> all = donationRepository.findAll().stream()
                .sorted(Comparator.comparing(Donation::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        List<Map<String, Object>> rows = new ArrayList<>();
        for (Donation d : all) {
            if (donationReference != null && !donationReference.isBlank()
                    && (d.getDonationReference() == null
                    || !d.getDonationReference().toLowerCase(Locale.ROOT).contains(donationReference.trim().toLowerCase(Locale.ROOT)))) {
                continue;
            }
            if (staffCode != null && !staffCode.isBlank()
                    && (d.getStaff() == null || !staffCode.trim().equalsIgnoreCase(d.getStaff().getStaffCode()))) {
                continue;
            }
            if (projectCode != null && !projectCode.isBlank()
                    && (d.getCollectionProject() == null || !projectCode.trim().equalsIgnoreCase(d.getCollectionProject().getProjectCode()))) {
                continue;
            }
            if (status != null && !status.isBlank()
                    && !status.trim().equalsIgnoreCase(d.getStatus())) {
                continue;
            }
            if (dateFrom != null || dateTo != null) {
                LocalDate createdDate = d.getCreatedAt() != null
                        ? d.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate()
                        : null;
                if (createdDate == null) continue;
                if (dateFrom != null && createdDate.isBefore(dateFrom)) continue;
                if (dateTo != null && createdDate.isAfter(dateTo)) continue;
            }

            Payment payment = paymentRepository.findTopByDonationIdOrderByCreatedAtDesc(d.getId()).orElse(null);
            if (payerUpiId != null && !payerUpiId.isBlank()) {
                String u = payment != null ? payment.getPayerUpiId() : null;
                if (u == null || !u.toLowerCase(Locale.ROOT).contains(payerUpiId.trim().toLowerCase(Locale.ROOT))) {
                    continue;
                }
            }

            rows.add(mapDetail(d, payment));
        }
        return rows;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getDonationPaymentDetail(String donationReference, String adminActor, String clientIp) {
        Donation d = donationRepository.findByDonationReference(donationReference.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Donation not found: " + donationReference));
        Payment payment = paymentRepository.findTopByDonationIdOrderByCreatedAtDesc(d.getId()).orElse(null);
        auditLogService.record(
                adminActor,
                "ADMIN_PAYMENT_DETAIL_VIEWED",
                "DONATION",
                d.getDonationReference(),
                clientIp,
                "Viewed complete payment intelligence including payer UPI if present");
        return mapDetail(d, payment);
    }

    @Transactional(readOnly = true)
    public String exportPaymentIntelligenceCsv(
            String donationReference,
            String payerUpiId,
            String staffCode,
            String projectCode,
            String status,
            LocalDate dateFrom,
            LocalDate dateTo,
            String adminActor,
            String clientIp) {
        List<Map<String, Object>> rows = listPaymentIntelligence(
                donationReference, payerUpiId, staffCode, projectCode, status, dateFrom, dateTo, adminActor, clientIp);
        StringBuilder sb = new StringBuilder();
        sb.append("DonationReference,DonorName,DonorPhone,DonorEmail,PayerUpiId,PaymentMethod,PaymentMethodType,UpiChannel,Amount,Currency,Status,CashfreeOrderId,CashfreePaymentId,BankReference,PaymentTimestamp,StaffId,StaffCode,StaffName,ProjectCode,ProjectName,Programme,Purpose\n");
        for (Map<String, Object> r : rows) {
            sb.append(csv(r.get("donationReference"))).append(",")
              .append(csv(r.get("donorName"))).append(",")
              .append(csv(r.get("donorPhone"))).append(",")
              .append(csv(r.get("donorEmail"))).append(",")
              .append(csv(r.get("payerUpiId"))).append(",")
              .append(csv(r.get("paymentMethod"))).append(",")
              .append(csv(r.get("paymentMethodType"))).append(",")
              .append(csv(r.get("upiChannel"))).append(",")
              .append(csv(r.get("amount"))).append(",")
              .append(csv(r.get("currency"))).append(",")
              .append(csv(r.get("status"))).append(",")
              .append(csv(r.get("cfOrderId"))).append(",")
              .append(csv(r.get("providerPaymentId"))).append(",")
              .append(csv(r.get("bankReference"))).append(",")
              .append(csv(r.get("paymentTimestamp"))).append(",")
              .append(csv(r.get("staffId"))).append(",")
              .append(csv(r.get("staffCode"))).append(",")
              .append(csv(r.get("staffName"))).append(",")
              .append(csv(r.get("projectCode"))).append(",")
              .append(csv(r.get("projectName"))).append(",")
              .append(csv(r.get("programmeName"))).append(",")
              .append(csv(r.get("purpose"))).append("\n");
        }
        return sb.toString();
    }

    private Map<String, Object> mapDetail(Donation d, Payment p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("donationReference", d.getDonationReference());
        m.put("donorName", d.isAnonymous() ? "Anonymous Donor" : d.getDonorName());
        m.put("donorPhone", d.getDonorPhone());
        m.put("donorEmail", d.getDonorEmail());
        m.put("payerUpiId", p != null ? p.getPayerUpiId() : null);
        m.put("paymentMethod", d.getPaymentMethod());
        m.put("paymentMethodType", p != null ? p.getPaymentMethodType() : null);
        m.put("upiChannel", p != null ? p.getUpiChannel() : null);
        m.put("paymentGroup", p != null ? p.getPaymentGroup() : null);
        m.put("amount", d.getAmount());
        m.put("currency", d.getCurrency());
        m.put("status", d.getStatus());
        m.put("cfOrderId", p != null ? p.getCfOrderId() : null);
        m.put("providerOrderId", p != null ? p.getProviderOrderId() : null);
        m.put("providerPaymentId", p != null ? p.getProviderPaymentId() : null);
        m.put("bankReference", p != null ? p.getBankReference() : null);
        m.put("paymentTimestamp", p != null && p.getGatewayPaymentTime() != null
                ? p.getGatewayPaymentTime()
                : (d.getConfirmedAt() != null ? d.getConfirmedAt() : d.getCreatedAt()));
        m.put("verifiedAt", p != null ? p.getVerifiedAt() : null);
        m.put("createdAt", d.getCreatedAt());
        m.put("staffId", d.getStaff() != null ? d.getStaff().getId() : null);
        m.put("staffCode", d.getStaff() != null ? d.getStaff().getStaffCode() : null);
        m.put("staffName", d.getStaff() != null && d.getStaff().getAdminUser() != null
                ? d.getStaff().getAdminUser().getFullName() : null);
        m.put("projectCode", d.getCollectionProject() != null ? d.getCollectionProject().getProjectCode() : null);
        m.put("projectName", d.getCollectionProject() != null ? d.getCollectionProject().getName() : null);
        m.put("programmeCode", d.getProgramme() != null ? d.getProgramme().getCode() : null);
        m.put("programmeName", d.getProgramme() != null ? d.getProgramme().getName() : null);
        String purpose = d.getCollectionProject() != null
                ? d.getCollectionProject().getName()
                : (d.getProgramme() != null ? d.getProgramme().getName() : null);
        if (d.getDedicationMessage() != null && !d.getDedicationMessage().isBlank()) {
            purpose = (purpose != null ? purpose + " — " : "") + d.getDedicationMessage();
        }
        m.put("purpose", purpose);
        return m;
    }

    private String csv(Object val) {
        if (val == null) return "";
        String s = String.valueOf(val);
        if (!s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0) {
            s = "'" + s;
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
