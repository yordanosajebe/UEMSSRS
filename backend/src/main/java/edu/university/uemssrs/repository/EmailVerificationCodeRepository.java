package edu.university.uemssrs.repository;

import edu.university.uemssrs.entity.EmailVerificationCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;
import java.time.OffsetDateTime;

@Repository
public interface EmailVerificationCodeRepository extends JpaRepository<EmailVerificationCode, UUID> {

    Optional<EmailVerificationCode> findTopByCaseReferenceIgnoreCaseOrderByCreatedAtDesc(String caseReference);

    long countByCaseReferenceIgnoreCaseAndCreatedAtAfter(String caseReference, OffsetDateTime after);

    boolean existsByCaseReferenceIgnoreCaseAndEmailIgnoreCaseAndVerifiedTrue(String caseReference, String email);

    Optional<EmailVerificationCode> findBySessionToken(String sessionToken);
}
