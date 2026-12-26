package com.engage.config;

import com.engage.audience.document.AudienceDestinationDocument;
import com.engage.calculated.document.CalculatedAttributeDocument;
import com.engage.coupon.document.CouponAssignmentDocument;
import com.engage.coupon.document.CouponPoolDocument;
import com.engage.alert.document.AlertRuleDocument;
import com.engage.analytics.document.SavedDashboardDocument;
import com.engage.export.document.DataExportDocument;
import com.engage.personalization.document.PlacementDocument;
import com.engage.subscription.document.SubscriptionGroupDocument;
import com.engage.subscription.document.SubscriptionMembershipDocument;
import com.engage.suppression.document.SuppressionDocument;
import com.engage.tracking.document.PreferenceTokenDocument;
import com.engage.apikey.document.ApiKeyDocument;
import com.engage.auth.document.PasswordResetTokenDocument;
import com.engage.campaign.document.CampaignTriggerDocument;
import com.engage.delivery.document.CardMessageDocument;
import com.engage.delivery.document.OnSiteMessageDocument;
import com.engage.delivery.document.QueuedDeliveryDocument;
import com.engage.survey.document.SurveyDocument;
import com.engage.survey.document.SurveyResponseDocument;
import com.engage.tracking.document.MessageEngagementDocument;
import com.engage.tracking.document.TrackingLinkDocument;
import com.engage.webhook.document.WebhookAttemptDocument;
import com.engage.webhook.document.WebhookEndpointDocument;
import com.engage.audit.document.AuditLogDocument;
import com.engage.campaign.document.CampaignAudienceDocument;
import com.engage.campaign.document.CampaignDocument;
import com.engage.catalog.document.CatalogItemDocument;
import com.engage.consent.document.ConsentDocument;
import com.engage.channel.document.ChannelConfigDocument;
import com.engage.delivery.document.DeliveryLogDocument;
import com.engage.delivery.document.InAppMessageDocument;
import com.engage.auth.document.RefreshTokenDocument;
import com.engage.auth.document.UserDocument;
import com.engage.customer.document.CustomAttributeDefinitionDocument;
import com.engage.customer.document.CustomerIdentityDocument;
import com.engage.customer.document.CustomerProfileDocument;
import com.engage.customer.document.IdentityConflictDocument;
import com.engage.customer.document.ProfileMergeDocument;
import com.engage.event.document.CustomerEventDocument;
import com.engage.journey.document.JourneyDocument;
import com.engage.journey.document.JourneyEnrollmentDocument;
import com.engage.segment.document.SegmentDocument;
import com.engage.template.document.MessageTemplateDocument;
import com.engage.transactional.document.TransactionalMessageDocument;
import com.engage.transactional.document.TransactionalTriggerDocument;
import com.engage.segment.document.SegmentMembershipDocument;
import com.engage.organization.document.InvitationDocument;
import com.engage.organization.document.MembershipDocument;
import com.engage.organization.document.OrganizationDocument;
import com.engage.organization.document.RoleDefinitionDocument;
import com.engage.organization.document.WorkspaceDocument;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.IndexOperations;
import org.springframework.data.mongodb.core.index.IndexResolver;
import org.springframework.data.mongodb.core.mapping.MongoMappingContext;
import org.springframework.stereotype.Component;

@Component
public class MongoIndexInitializer implements ApplicationRunner {

    private final MongoTemplate mongoTemplate;
    private final MongoMappingContext mappingContext;

    public MongoIndexInitializer(MongoTemplate mongoTemplate, MongoMappingContext mappingContext) {
        this.mongoTemplate = mongoTemplate;
        this.mappingContext = mappingContext;
    }

    @Override
    public void run(ApplicationArguments args) {
        ensureIndexes(UserDocument.class);
        ensureIndexes(RefreshTokenDocument.class);
        ensureIndexes(OrganizationDocument.class);
        ensureIndexes(WorkspaceDocument.class);
        ensureIndexes(MembershipDocument.class);
        ensureIndexes(RoleDefinitionDocument.class);
        ensureIndexes(InvitationDocument.class);
        ensureIndexes(AuditLogDocument.class);
        ensureIndexes(CustomerProfileDocument.class);
        ensureIndexes(CustomerIdentityDocument.class);
        ensureIndexes(IdentityConflictDocument.class);
        ensureIndexes(ProfileMergeDocument.class);
        ensureIndexes(CustomAttributeDefinitionDocument.class);
        ensureIndexes(CustomerEventDocument.class);
        ensureIndexes(SegmentDocument.class);
        ensureIndexes(SegmentMembershipDocument.class);
        ensureIndexes(CampaignDocument.class);
        ensureIndexes(ChannelConfigDocument.class);
        ensureIndexes(JourneyDocument.class);
        ensureIndexes(JourneyEnrollmentDocument.class);
        ensureIndexes(CampaignAudienceDocument.class);
        ensureIndexes(MessageTemplateDocument.class);
        ensureIndexes(ConsentDocument.class);
        ensureIndexes(CatalogItemDocument.class);
        ensureIndexes(ApiKeyDocument.class);
        ensureIndexes(TransactionalMessageDocument.class);
        ensureIndexes(TransactionalTriggerDocument.class);
        ensureIndexes(DeliveryLogDocument.class);
        ensureIndexes(InAppMessageDocument.class);
        ensureIndexes(PasswordResetTokenDocument.class);
        ensureIndexes(TrackingLinkDocument.class);
        ensureIndexes(MessageEngagementDocument.class);
        ensureIndexes(CampaignTriggerDocument.class);
        ensureIndexes(QueuedDeliveryDocument.class);
        ensureIndexes(WebhookEndpointDocument.class);
        ensureIndexes(WebhookAttemptDocument.class);
        ensureIndexes(CardMessageDocument.class);
        ensureIndexes(OnSiteMessageDocument.class);
        ensureIndexes(SavedDashboardDocument.class);
        ensureIndexes(SurveyDocument.class);
        ensureIndexes(SurveyResponseDocument.class);
        ensureIndexes(SuppressionDocument.class);
        ensureIndexes(SubscriptionGroupDocument.class);
        ensureIndexes(SubscriptionMembershipDocument.class);
        ensureIndexes(PlacementDocument.class);
        ensureIndexes(AlertRuleDocument.class);
        ensureIndexes(DataExportDocument.class);
        ensureIndexes(PreferenceTokenDocument.class);
        ensureIndexes(CouponPoolDocument.class);
        ensureIndexes(CouponAssignmentDocument.class);
        ensureIndexes(CalculatedAttributeDocument.class);
        ensureIndexes(AudienceDestinationDocument.class);
    }

    private void ensureIndexes(Class<?> type) {
        IndexOperations indexOperations = mongoTemplate.indexOps(type);
        IndexResolver resolver = IndexResolver.create(mappingContext);
        resolver.resolveIndexFor(type).forEach(indexOperations::ensureIndex);
    }
}
