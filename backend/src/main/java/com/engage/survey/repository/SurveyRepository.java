package com.engage.survey.repository;

import com.engage.survey.document.SurveyDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface SurveyRepository extends MongoRepository<SurveyDocument, String> {
    List<SurveyDocument> findByTenantIdOrderByCreatedAtDesc(String tenantId);

    Optional<SurveyDocument> findByTenantIdAndSurveyId(String tenantId, String surveyId);
}
