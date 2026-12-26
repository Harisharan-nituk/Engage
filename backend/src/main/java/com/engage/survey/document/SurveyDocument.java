package com.engage.survey.document;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("surveys")
@CompoundIndex(name = "tenant_survey", def = "{'tenantId': 1, 'surveyId': 1}", unique = true)
public class SurveyDocument {

    @Id
    private String id;
    private String tenantId;
    private String surveyId;
    private String name;
    private String question;
    private String status;

    @CreatedDate
    private Instant createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getSurveyId() { return surveyId; }
    public void setSurveyId(String surveyId) { this.surveyId = surveyId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
