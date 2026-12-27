package org.mahavirtrust.backend.dto.donation;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record SubmitManualSbiUtrRequest(
        @NotBlank(message = "Please select a donation programme")
        String programmeCode,

        @NotNull(message = "Donation amount is required")
        @DecimalMin(value = "1.00", message = "Minimum voluntary contribution is INR 1")
        @DecimalMax(value = "10000000.00", message = "Contribution exceeds maximum limit")
        BigDecimal amount,

        @NotBlank(message = "Donor full name is required for accounting records")
        @Size(max = 160)
        String donorName,

        @Email(message = "Please enter a valid email address")
        @Size(max = 255)
        String donorEmail,

        @Size(max = 30)
        String donorPhone,

        @Size(max = 500)
        String donorAddress,

        @Pattern(regexp = "^$|^[A-Z]{5}[0-9]{4}[A-Z]{1}$", message = "Optional PAN must be a valid 10-character PAN")
        String donorPan,

        @Size(max = 300)
        String dedicationMessage,

        Boolean anonymous,

        Boolean communicationConsent,

        Boolean whatsappConsent,

        @NotBlank(message = "UTR / bank transaction reference is required")
        @Size(min = 8, max = 64, message = "UTR / bank reference must be between 8 and 64 characters")
        String utrReference,

        @NotNull(message = "Transfer date is required")
        LocalDate transferDate,

        @Size(max = 120)
        String paymentModeNote,

        @Size(max = 500)
        String proofSummary,

        @Size(max = 64)
        String existingDonationReference,

        @Size(max = 120)
        String staffQrToken,

        @Size(max = 40)
        String collectionProjectCode
) {
    public SubmitManualSbiUtrRequest {
        if (anonymous == null) {
            anonymous = Boolean.FALSE;
        }
        if (communicationConsent == null) {
            communicationConsent = Boolean.TRUE;
        }
        if (whatsappConsent == null) {
            whatsappConsent = Boolean.FALSE;
        }
    }

    public boolean isAnonymous() {
        return Boolean.TRUE.equals(this.anonymous);
    }
    public SubmitManualSbiUtrRequest(
            String programmeCode,
            BigDecimal amount,
            String donorName,
            String donorEmail,
            String donorPhone,
            String donorAddress,
            String donorPan,
            String dedicationMessage,
            boolean anonymous,
            Boolean communicationConsent,
            Boolean whatsappConsent,
            String utrReference,
            LocalDate transferDate,
            String paymentModeNote,
            String proofSummary,
            String existingDonationReference) {
        this(programmeCode, amount, donorName, donorEmail, donorPhone, donorAddress, donorPan,
                dedicationMessage, anonymous, communicationConsent, whatsappConsent, utrReference,
                transferDate, paymentModeNote, proofSummary, existingDonationReference, null, null);
    }

    public SubmitManualSbiUtrRequest(
            String programmeCode,
            BigDecimal amount,
            String donorName,
            String donorEmail,
            String donorPhone,
            String donorAddress,
            String donorPan,
            String dedicationMessage,
            boolean anonymous,
            Boolean communicationConsent,
            String utrReference,
            LocalDate transferDate,
            String paymentModeNote,
            String proofSummary,
            String existingDonationReference) {
        this(programmeCode, amount, donorName, donorEmail, donorPhone, donorAddress, donorPan,
                dedicationMessage, anonymous, communicationConsent, Boolean.FALSE, utrReference,
                transferDate, paymentModeNote, proofSummary, existingDonationReference, null, null);
    }
}
