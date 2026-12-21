-- Adds the report reference binding used by reference-scoped email verification.
-- Existing challenge rows are preserved with a NULL reference and are not accepted
-- by the new verification flow.
ALTER TABLE email_verification_codes
    ADD COLUMN IF NOT EXISTS case_reference VARCHAR(50);

CREATE INDEX IF NOT EXISTS idx_email_verif_case_ref
    ON email_verification_codes (case_reference);
