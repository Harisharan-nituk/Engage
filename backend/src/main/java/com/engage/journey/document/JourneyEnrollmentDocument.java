package com.engage.journey.document;

import com.engage.journey.enums.EnrollmentStatus;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document("journey_enrollments")
@CompoundIndex(name = "tenant_journey_customer", def = "{'tenantId': 1, 'journeyId': 1, 'customerId': 1}", unique = true)
@CompoundIndex(name = "tenant_customer", def = "{'tenantId': 1, 'customerId': 1}")
public class JourneyEnrollmentDocument {

    @Id
    private String id;
    private String tenantId;
    private String enrollmentId;
    private String journeyId;
    private String customerId;
    private EnrollmentStatus status;
    private int currentStepIndex;
    private Instant stepStartedAt;
    private Instant completedAt;
    private boolean deliveryAttempted;

    @CreatedDate
    private Instant enrolledAt;

    @LastModifiedDate
    private Instant updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getEnrollmentId() { return enrollmentId; }
    public void setEnrollmentId(String enrollmentId) { this.enrollmentId = enrollmentId; }
    public String getJourneyId() { return journeyId; }
    public void setJourneyId(String journeyId) { this.journeyId = journeyId; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public EnrollmentStatus getStatus() { return status; }
    public void setStatus(EnrollmentStatus status) { this.status = status; }
    public int getCurrentStepIndex() { return currentStepIndex; }
    public void setCurrentStepIndex(int currentStepIndex) { this.currentStepIndex = currentStepIndex; }
    public Instant getStepStartedAt() { return stepStartedAt; }
    public void setStepStartedAt(Instant stepStartedAt) { this.stepStartedAt = stepStartedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
    public boolean isDeliveryAttempted() { return deliveryAttempted; }
    public void setDeliveryAttempted(boolean deliveryAttempted) { this.deliveryAttempted = deliveryAttempted; }
    public Instant getEnrolledAt() { return enrolledAt; }
    public void setEnrolledAt(Instant enrolledAt) { this.enrolledAt = enrolledAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
