export type ApiResponse<T> = {
  success: boolean
  message: string
  data: T
  errors?: { field: string; message: string }[]
  timestamp: string
}

export type Role =
  | 'SUPER_ADMIN'
  | 'ORGANIZATION_ADMIN'
  | 'MARKETING_MANAGER'
  | 'CAMPAIGN_MANAGER'
  | 'ANALYST'
  | 'DEVELOPER'
  | 'VIEWER'

export type AuthSession = {
  accessToken: string | null
  refreshToken: string | null
  expiresInSeconds: number
  user: { id: string; email: string; firstName: string; lastName: string }
  organization: { id: string; name: string; slug: string }
  workspace: { id: string; name: string; environment: string }
  role: Role
  permissions: string[]
  memberships: { organizationId: string; organizationName: string; role: Role }[]
}

export type Organization = {
  id: string
  name: string
  slug: string
  status: string
  campaignApprovalRequired: boolean
  maxMessagesPerCustomerPerDay: number
  quietHoursEnabled: boolean
  quietHoursStartHour: number
  quietHoursEndHour: number
  timezone?: string
  allowedIps?: string[]
  createdAt: string
  updatedAt: string
}

export type Workspace = {
  id: string
  name: string
  environment: 'SANDBOX' | 'LIVE'
  defaultWorkspace: boolean
  createdAt: string
}

export type Member = {
  membershipId: string
  userId: string
  email: string
  firstName: string
  lastName: string
  role: Role
  status: string
  createdAt: string
}

export type Invitation = {
  id: string
  email: string
  role: Role
  status: string
  expiresAt: string
  invitationToken?: string
  emailDeliveryConfigured: boolean
}

export type RoleDefinition = {
  role: Role
  permissions: string[]
}

export type AuditLog = {
  id: string
  actorUserId: string
  action: string
  resourceType: string
  resourceId: string
  metadata?: Record<string, unknown>
  createdAt: string
}

export type PageResponse<T> = {
  items: T[]
  page: number
  size: number
  totalItems: number
  totalPages: number
}

export type CustomerSummary = {
  customerId: string
  externalId?: string
  email?: string
  phone?: string
  firstName?: string
  lastName?: string
  country?: string
  city?: string
  status: string
  lastActiveAt?: string
  createdAt: string
}

export type CustomerIdentity = {
  type: string
  value: string
  createdAt: string
}

export type CustomerEvent = {
  eventId: string
  customerId?: string
  anonymousId?: string
  eventName: string
  occurredAt: string
  properties?: Record<string, unknown>
  source?: string
  platform?: string
  sessionId?: string
  conflictId?: string
  createdAt?: string
}

export type IngestEventResponse = {
  event: CustomerEvent
  duplicate: boolean
  createdCustomer: boolean
  conflict: boolean
  conflictId?: string
}

export type EventOverview = {
  storedEvents: number
}

export type Customer360 = CustomerSummary & {
  gender?: string
  dateOfBirth?: string
  language?: string
  customAttributes?: Record<string, unknown>
  registrationDate?: string
  identities: CustomerIdentity[]
  recentEvents: CustomerEvent[]
  eventCount: number
  segmentMemberships: string[]
  campaignHistory: string[]
  journeyHistory: string[]
}

export type UpsertCustomerResponse = {
  customer: CustomerSummary | null
  created: boolean
  conflict: boolean
  conflictId?: string
}

export type IdentityConflict = {
  id: string
  customerIds: string[]
  incomingIdentities: Record<string, string>
  status: string
  createdAt: string
}

export type CustomerOverview = {
  activeProfiles: number
  openConflicts: number
}

export type CustomAttribute = {
  key: string
  label: string
  dataType: string
  createdAt: string
}

export type SegmentRule = {
  type: string
  field: string
  operator: string
  value?: string
  withinDays?: number
  minCount?: number
}

export type Segment = {
  segmentId: string
  name: string
  description?: string
  status: string
  match: string
  rules: SegmentRule[]
  memberCount: number
  lastEvaluatedAt?: string
  createdAt: string
}

export type SegmentMember = {
  customerId: string
  email?: string
  phone?: string
  firstName?: string
  lastName?: string
  city?: string
}

export type SegmentOverview = {
  activeSegments: number
}

export type Campaign = {
  campaignId: string
  name: string
  channel: string
  kind?: string
  triggerEventName?: string
  intervalHours?: number
  nextRunAt?: string
  conversionEventName?: string
  conversionWindowHours?: number
  variantBSubject?: string
  variantBBody?: string
  variantBPercent?: number
  optimizeSendTime?: boolean
  displayType?: string
  couponPoolId?: string
  segmentId: string
  segmentName: string
  subject?: string
  body: string
  status: string
  audienceCount: number
  holdoutPercent: number
  holdoutCount: number
  deliveryAttempted: boolean
  channelConfigured: boolean
  deliveryConfigured: boolean
  approvedAt?: string
  publishedAt?: string
  createdAt: string
  contentBlocks?: { type: string; text: string; href?: string }[]
}

export type CampaignOverview = {
  campaigns: number
  publishedCampaigns: number
}

export type ChannelConfig = {
  channel: string
  provider?: string
  senderIdentity?: string
  endpoint?: string
  enabled: boolean
  configured: boolean
  credentialPresent: boolean
  deliveryAdapterAvailable: boolean
  deliveryReady: boolean
  updatedAt?: string
}

export type ChannelOverview = {
  configuredChannels: number
  deliveryReadyChannels: number
}

export type JourneyStep = {
  type: string
  waitHours?: number
  campaignId?: string
  campaignName?: string
  eventName?: string
}

export type Journey = {
  journeyId: string
  name: string
  segmentId: string
  segmentName: string
  status: string
  steps: JourneyStep[]
  executionAttempted: boolean
  executionReady: boolean
  publishedAt?: string
  createdAt: string
}

export type JourneyOverview = {
  journeys: number
  publishedJourneys: number
}

export type NamedCount = {
  name: string
  count: number
  uniqueCustomers: number
}

export type CustomerAnalytics = {
  activeProfiles: number
  storedEvents: number
  customersWithEvents: number
  eventCounts: NamedCount[]
}

export type DeliveryLog = {
  deliveryId: string
  sourceType: string
  sourceId: string
  customerId?: string
  channel: string
  status: string
  destination?: string
  providerMessageId?: string
  error?: string
  renderedSubject?: string
  renderedBody?: string
  createdAt: string
}

export type InAppMessage = {
  messageId: string
  customerId: string
  sourceId?: string
  title: string
  body: string
  read: boolean
  displayType?: string
  createdAt: string
}

export type CampaignAnalytics = {
  campaigns: number
  publishedCampaigns: number
  publishedAudience: number
  campaignsWithDeliveryAttempted: number
  sent: number
  opens: number
  clicks: number
  conversions: number
  items: {
    campaignId: string
    name: string
    channel: string
    status: string
    audienceCount: number
    deliveryAttempted: boolean
    sent: number
    failed: number
    skipped: number
    opens: number
    clicks: number
    unsubscribes: number
    conversions: number
  }[]
}

export type FunnelAnalytics = {
  steps: { eventName: string; customers: number }[]
}

export type CohortAnalytics = {
  cohorts: {
    cohort: string
    customers: number
    customersWithEvents: number
    storedEvents: number
  }[]
}

export type RetentionAnalytics = {
  days: number
  eligibleCustomers: number
  retainedCustomers: number
}

export type PathAnalytics = {
  direction: string
  eventName: string
  steps: number
  windowHours: number
  collapseRepeats: boolean
  startingCustomers: number
  nodes: {
    id: string
    step: number
    eventName: string
    customers: number
    dropOff: boolean
    entry: boolean
  }[]
  links: {
    source: string
    target: string
    customers: number
  }[]
}

export type MessageTemplate = {
  templateId: string
  name: string
  channel: string
  subject?: string
  body: string
  createdAt: string
  updatedAt: string
}

export type PersonalizationPreview = {
  customerId: string
  subject?: string
  body: string
  missingTokens: string[]
}

export type TransactionalMessage = {
  messageId: string
  name: string
  eventName: string
  channel: string
  subject?: string
  body: string
  status: string
  publishedAt?: string
  createdAt: string
}

export type TransactionalTrigger = {
  triggerId: string
  messageId: string
  messageName: string
  customerId: string
  eventId: string
  eventName: string
  channel: string
  deliveryAttempted: boolean
  skippedDueToConsent: boolean
  skippedDueToFrequencyCap: boolean
  createdAt: string
}

export type CatalogItem = {
  itemId: string
  sku: string
  name: string
  category?: string
  price?: number
  available: boolean
  createdAt: string
}

export type RankedRecommendation = {
  itemId: string
  sku: string
  name: string
  category?: string
  price?: number
  available: boolean
  score: number
  strategy: string
  reason: string
}

export type RfmAnalytics = {
  purchaseEventName: string
  customersWithPurchases: number
  segments: NamedCount[]
  customers: {
    customerId: string
    recencyDays: number
    frequency: number
    monetary: number
    recencyScore: number
    frequencyScore: number
    monetaryScore: number
    segment: string
  }[]
}

export type Prediction = {
  customerId: string
  churnScore: number
  conversionScore: number
  dormancyScore: number
  bestHourUtc?: number
  preferredChannel?: string
  reason: string
}

export type Reachability = {
  activeProfiles: number
  withEmail: number
  withPhone: number
  withPushToken: number
  withWebPush: number
  emailOptedOut: number
  smsOptedOut: number
  pushOptedOut: number
}

export type SourceAnalytics = {
  storedEvents: number
  sessions: number
  sources: NamedCount[]
  platforms: NamedCount[]
  uninstallEvents: number
}

export type SavedDashboard = {
  dashboardId: string
  name: string
  widgets: string[]
  values: Record<string, number>
  updatedAt: string
}

export type Survey = {
  surveyId: string
  name: string
  question: string
  status: string
  responses: number
  averageScore?: number
  nps?: number
  createdAt: string
}

export type WebhookEndpoint = {
  webhookId: string
  url: string
  enabled: boolean
  events: string[]
  secretPresent: boolean
  secret?: string
  createdAt: string
}

export type WebhookAttempt = {
  webhookId: string
  eventName: string
  status: string
  httpStatus?: number
  error?: string
  createdAt: string
}

export type ConsentRecord = {
  customerId: string
  channel: string
  status: string
  updatedAt: string
}

export type ApiKey = {
  keyId: string
  name: string
  prefix: string
  revoked: boolean
  lastUsedAt?: string
  createdAt: string
  secret?: string
}

export type JourneyEnrollment = {
  enrollmentId: string
  journeyId: string
  customerId: string
  status: string
  currentStepIndex: number
  stepStartedAt?: string
  enrolledAt: string
  completedAt?: string
  deliveryAttempted: boolean
}
