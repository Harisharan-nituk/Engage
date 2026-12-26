package com.engage.survey.service;

import com.engage.audit.service.AuditService;
import com.engage.common.exception.ApiException;
import com.engage.common.tenant.TenantContext;
import com.engage.customer.enums.ProfileStatus;
import com.engage.customer.repository.CustomerProfileRepository;
import com.engage.survey.document.SurveyDocument;
import com.engage.survey.document.SurveyResponseDocument;
import com.engage.survey.dto.CreateSurveyRequest;
import com.engage.survey.dto.SurveyResponseSubmitRequest;
import com.engage.survey.dto.SurveyViewResponse;
import com.engage.survey.repository.SurveyRepository;
import com.engage.survey.repository.SurveyResponseRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class SurveyService {

    private final SurveyRepository surveyRepository;
    private final SurveyResponseRepository responseRepository;
    private final CustomerProfileRepository profileRepository;
    private final AuditService auditService;

    public SurveyService(
            SurveyRepository surveyRepository,
            SurveyResponseRepository responseRepository,
            CustomerProfileRepository profileRepository,
            AuditService auditService
    ) {
        this.surveyRepository = surveyRepository;
        this.responseRepository = responseRepository;
        this.profileRepository = profileRepository;
        this.auditService = auditService;
    }

    public List<SurveyViewResponse> list() {
        String tenantId = TenantContext.requireTenantId();
        return surveyRepository.findByTenantIdOrderByCreatedAtDesc(tenantId).stream()
                .map(survey -> toView(tenantId, survey))
                .toList();
    }

    public SurveyViewResponse create(CreateSurveyRequest request) {
        String tenantId = TenantContext.requireTenantId();
        SurveyDocument survey = new SurveyDocument();
        survey.setTenantId(tenantId);
        survey.setSurveyId("srv_" + UUID.randomUUID().toString().replace("-", ""));
        survey.setName(request.name().trim());
        survey.setQuestion(request.question().trim());
        survey.setStatus("PUBLISHED");
        survey = surveyRepository.save(survey);
        auditService.recordCurrent("SURVEY_CREATED", "survey", survey.getSurveyId(), Map.of("name", survey.getName()));
        return toView(tenantId, survey);
    }

    public SurveyViewResponse submit(String surveyId, SurveyResponseSubmitRequest request) {
        String tenantId = TenantContext.requireTenantId();
        SurveyDocument survey = surveyRepository.findByTenantIdAndSurveyId(tenantId, surveyId)
                .orElseThrow(() -> ApiException.notFound("Survey not found"));
        profileRepository.findByTenantIdAndCustomerId(tenantId, request.customerId())
                .filter(profile -> profile.getStatus() == ProfileStatus.ACTIVE)
                .orElseThrow(() -> ApiException.notFound("Customer not found"));
        SurveyResponseDocument response = new SurveyResponseDocument();
        response.setTenantId(tenantId);
        response.setSurveyId(surveyId);
        response.setCustomerId(request.customerId());
        response.setScore(request.score());
        response.setComment(request.comment());
        responseRepository.save(response);
        return toView(tenantId, survey);
    }

    private SurveyViewResponse toView(String tenantId, SurveyDocument survey) {
        List<SurveyResponseDocument> responses = responseRepository.findByTenantIdAndSurveyIdOrderByCreatedAtDesc(tenantId, survey.getSurveyId());
        Double average = responses.isEmpty() ? null : responses.stream().mapToInt(SurveyResponseDocument::getScore).average().orElse(0);
        Integer nps = null;
        if (!responses.isEmpty()) {
            long promoters = responses.stream().filter(item -> item.getScore() >= 9).count();
            long detractors = responses.stream().filter(item -> item.getScore() <= 6).count();
            nps = (int) Math.round(((promoters - detractors) * 100.0) / responses.size());
        }
        return new SurveyViewResponse(
                survey.getSurveyId(),
                survey.getName(),
                survey.getQuestion(),
                survey.getStatus(),
                responses.size(),
                average,
                nps,
                survey.getCreatedAt()
        );
    }
}
