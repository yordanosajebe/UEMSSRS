package edu.university.uemssrs.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RevokeRoleRequest {

    @NotBlank(message = "A revocation reason is required")
    @Size(max = 1000, message = "Revocation reason cannot exceed 1000 characters")
    private String revocationReason;

    public RevokeRoleRequest() {
    }

    public String getRevocationReason() {
        return revocationReason;
    }

    public void setRevocationReason(String revocationReason) {
        this.revocationReason = revocationReason;
    }
}