package org.mahavirtrust.backend.dto.donation;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record InitiateDonationRequest(
        @NotBlank(message = "Please select a donation programme")
        String programmeCode,

        @NotNull(message = "Donation amount is required")
        @DecimalMin(value = "1.00", message = "Minimum voluntary contribution is INR 1")
        @DecimalMax(value = "10000000.00", message = "Single online contribution exceeds gateway limit")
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

        @Pattern(regexp = "UPI_QR|GATEWAY_CHECKOUT", message = "Payment method must be UPI_QR or GATEWAY_CHECKOUT")
        String paymentMethod,

        Boolean communicationConsent,

        Boolean whatsappConsent,

        @Size(max = 100)
        String staffQrToken,

        @Size(max = 40)
        String collectionProjectCode
) {
    public InitiateDonationRequest {
        if (anonymous == null) {
            anonymous = Boolean.FALSE;
        }
        if (paymentMethod == null || paymentMethod.isBlank()) {
            paymentMethod = "GATEWAY_CHECKOUT";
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
    public InitiateDonationRequest(
            String programmeCode,
            BigDecimal amount,
            String donorName,
            String donorEmail,
            String donorPhone,
            String donorAddress,
            String donorPan,
            String dedicationMessage,
            boolean anonymous,
            String paymentMethod) {
        this(programmeCode, amount, donorName, donorEmail, donorPhone, donorAddress, donorPan,
                dedicationMessage, anonymous, paymentMethod, Boolean.TRUE, Boolean.FALSE, null, null);
    }

    public InitiateDonationRequest(
            String programmeCode,
            BigDecimal amount,
            String donorName,
            String donorEmail,
            String donorPhone,
            String donorAddress,
            String donorPan,
            String dedicationMessage,
            boolean anonymous,
            String paymentMethod,
            Boolean communicationConsent) {
        this(programmeCode, amount, donorName, donorEmail, donorPhone, donorAddress, donorPan,
                dedicationMessage, anonymous, paymentMethod, communicationConsent, Boolean.FALSE, null, null);
    }

    public InitiateDonationRequest(
            String programmeCode,
            BigDecimal amount,
            String donorName,
            String donorEmail,
            String donorPhone,
            String donorAddress,
            String donorPan,
            String dedicationMessage,
            Boolean anonymous,
            String paymentMethod,
            Boolean communicationConsent,
            Boolean whatsappConsent) {
        this(programmeCode, amount, donorName, donorEmail, donorPhone, donorAddress, donorPan,
                dedicationMessage, anonymous, paymentMethod, communicationConsent, whatsappConsent, null, null);
    }
}
