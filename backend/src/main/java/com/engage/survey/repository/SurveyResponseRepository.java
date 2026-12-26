package com.engage.survey.repository;

import com.engage.survey.document.SurveyResponseDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface SurveyResponseRepository extends MongoRepository<SurveyResponseDocument, String> {
    List<SurveyResponseDocument> findByTenantIdAndSurveyIdOrderByCreatedAtDesc(String tenantId, String surveyId);
}
