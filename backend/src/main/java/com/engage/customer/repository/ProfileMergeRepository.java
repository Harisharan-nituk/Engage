package com.engage.customer.repository;

import com.engage.customer.document.ProfileMergeDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ProfileMergeRepository extends MongoRepository<ProfileMergeDocument, String> {
}
