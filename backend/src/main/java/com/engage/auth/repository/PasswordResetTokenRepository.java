package com.engage.auth.repository;

import com.engage.auth.document.PasswordResetTokenDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface PasswordResetTokenRepository extends MongoRepository<PasswordResetTokenDocument, String> {
    Optional<PasswordResetTokenDocument> findByTokenHash(String tokenHash);

    List<PasswordResetTokenDocument> findByUserIdAndUsedFalse(String userId);
}
