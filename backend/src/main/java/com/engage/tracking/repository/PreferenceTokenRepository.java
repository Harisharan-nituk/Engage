package com.engage.tracking.repository;

import com.engage.tracking.document.PreferenceTokenDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface PreferenceTokenRepository extends MongoRepository<PreferenceTokenDocument, String> {
    Optional<PreferenceTokenDocument> findByToken(String token);
}
