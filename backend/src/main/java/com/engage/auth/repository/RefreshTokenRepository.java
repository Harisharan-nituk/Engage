package com.engage.auth.repository;

import com.engage.auth.document.RefreshTokenDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface RefreshTokenRepository extends MongoRepository<RefreshTokenDocument, String> {
    Optional<RefreshTokenDocument> findByTokenHash(String tokenHash);

    void deleteByUserId(String userId);

    java.util.List<RefreshTokenDocument> findByUserId(String userId);
}
