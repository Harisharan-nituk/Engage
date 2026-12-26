import { Navigate, Route, Routes } from 'react-router-dom'
import { useAuth } from './auth/AuthContext'
import { AppShell } from './layout/AppShell'
import { AcceptInvitationPage } from './pages/AcceptInvitationPage'
import { AuditPage } from './pages/AuditPage'
import { CampaignAnalyticsPage } from './pages/CampaignAnalyticsPage'
import { CampaignDetailPage } from './pages/CampaignDetailPage'
import { CampaignsPage } from './pages/CampaignsPage'
import { CampaignEditorPage, JourneyEditorPage } from './pages/VisualEditors'
import { CatalogPage } from './pages/CatalogPage'
import { ChannelPage } from './pages/ChannelPage'
import { ConsentPage } from './pages/ConsentPage'
import { CohortAnalyticsPage } from './pages/CohortAnalyticsPage'
import { ComingSoonPage } from './pages/ComingSoonPage'
import { CustomerAnalyticsPage } from './pages/CustomerAnalyticsPage'
import { CustomerDetailPage } from './pages/CustomerDetailPage'
import { CustomersPage } from './pages/CustomersPage'
import { DashboardPage } from './pages/DashboardPage'
import { DeveloperPage } from './pages/DeveloperPage'
import { EventsPage } from './pages/EventsPage'
import { ForgotPasswordPage } from './pages/ForgotPasswordPage'
import { FunnelAnalyticsPage } from './pages/FunnelAnalyticsPage'
import { InsightsPages } from './pages/InsightsPages'
import { ResetPasswordPage } from './pages/ResetPasswordPage'
import { SurveysPage } from './pages/SurveysPage'
import { WebhooksPage } from './pages/WebhooksPage'
import { CardsPage } from './pages/CardsPage'
import { PathAnalyticsPage } from './pages/PathAnalyticsPage'
import { IdentityConflictsPage } from './pages/IdentityConflictsPage'
import { InboxPage } from './pages/InboxPage'
import { JourneyDetailPage } from './pages/JourneyDetailPage'
import { JourneysPage } from './pages/JourneysPage'
import { LoginPage } from './pages/LoginPage'
import { PermissionsPage } from './pages/PermissionsPage'
import { PersonalizationPage } from './pages/PersonalizationPage'
import { PreferencesPage } from './pages/PreferencesPage'
import {
  AlertsPage,
  CopyAssistantPage,
  ExportsPage,
  AudienceDestinationsPage,
  CalculatedAttributesPage,
  CouponsPage,
  FeedbackPage,
  InboundPage,
  InformPage,
  PlacementsPage,
  SubscriptionsPage,
  SuppressionsPage,
} from './pages/OperationsPages'
import { RegisterPage } from './pages/RegisterPage'
import { RetentionAnalyticsPage } from './pages/RetentionAnalyticsPage'
import { SegmentDetailPage } from './pages/SegmentDetailPage'
import { SegmentsPage } from './pages/SegmentsPage'
import { SettingsPage } from './pages/SettingsPage'
import { TeamPage } from './pages/TeamPage'
import { TemplatesPage } from './pages/TemplatesPage'
import { TransactionalPage } from './pages/TransactionalPage'

export default function App() {
  const { session, loading } = useAuth()

  if (loading) {
    return <div className="flex min-h-screen items-center justify-center text-slate-600">Loading workspace…</div>
  }

  return (
    <Routes>
      <Route path="/login" element={session ? <Navigate to="/" replace /> : <LoginPage />} />
      <Route path="/register" element={session ? <Navigate to="/" replace /> : <RegisterPage />} />
      <Route path="/accept-invitation" element={session ? <Navigate to="/" replace /> : <AcceptInvitationPage />} />
      <Route path="/forgot-password" element={session ? <Navigate to="/" replace /> : <ForgotPasswordPage />} />
      <Route path="/reset-password" element={session ? <Navigate to="/" replace /> : <ResetPasswordPage />} />
      <Route path="/preferences/:token" element={<PreferencesPage />} />
      <Route element={session ? <AppShell /> : <Navigate to="/login" replace />}>
        <Route path="/" element={<DashboardPage />} />
        <Route path="/customers" element={<CustomersPage />} />
        <Route path="/calculated-attributes" element={<CalculatedAttributesPage />} />
        <Route path="/audience-destinations" element={<AudienceDestinationsPage />} />
        <Route path="/coupons" element={<CouponsPage />} />
        <Route path="/feedback" element={<FeedbackPage />} />
        <Route path="/inbound" element={<InboundPage />} />
        <Route path="/customers/conflicts" element={<IdentityConflictsPage />} />
        <Route path="/customers/:customerId" element={<CustomerDetailPage />} />
        <Route path="/customer-analytics" element={<CustomerAnalyticsPage />} />
        <Route path="/events" element={<EventsPage />} />
        <Route path="/segments" element={<SegmentsPage />} />
        <Route path="/segments/:segmentId" element={<SegmentDetailPage />} />
        <Route path="/campaigns" element={<CampaignsPage />} />
        <Route path="/campaigns/editor" element={<CampaignEditorPage />} />
        <Route path="/campaigns/:campaignId/editor" element={<CampaignEditorPage />} />
        <Route path="/campaigns/:campaignId" element={<CampaignDetailPage />} />
        <Route path="/journeys" element={<JourneysPage />} />
        <Route path="/journeys/editor" element={<JourneyEditorPage />} />
        <Route path="/journeys/:journeyId/editor" element={<JourneyEditorPage />} />
        <Route path="/journeys/:journeyId" element={<JourneyDetailPage />} />
        <Route path="/templates" element={<TemplatesPage />} />
        <Route path="/personalization" element={<PersonalizationPage />} />
        <Route path="/placements" element={<PlacementsPage />} />
        <Route path="/copy" element={<CopyAssistantPage />} />
        <Route path="/inform" element={<InformPage />} />
        <Route path="/transactional" element={<TransactionalPage />} />
        <Route path="/catalog" element={<CatalogPage />} />
        <Route path="/inbox" element={<InboxPage />} />
        <Route path="/cards" element={<CardsPage kind="cards" />} />
        <Route path="/onsite" element={<CardsPage kind="onsite" />} />
        <Route path="/surveys" element={<SurveysPage />} />
        <Route path="/consent" element={<ConsentPage />} />
        <Route path="/suppressions" element={<SuppressionsPage />} />
        <Route path="/subscriptions" element={<SubscriptionsPage />} />
        <Route path="/exports" element={<ExportsPage />} />
        <Route path="/developer" element={<DeveloperPage />} />
        <Route path="/webhooks" element={<WebhooksPage />} />
        <Route path="/channels/:channelSlug" element={<ChannelPage />} />
        <Route path="/analytics/campaigns" element={<CampaignAnalyticsPage />} />
        <Route path="/analytics/funnels" element={<FunnelAnalyticsPage />} />
        <Route path="/analytics/paths" element={<PathAnalyticsPage />} />
        <Route path="/analytics/cohorts" element={<CohortAnalyticsPage />} />
        <Route path="/analytics/retention" element={<RetentionAnalyticsPage />} />
        <Route path="/analytics/rfm" element={<InsightsPages page="rfm" />} />
        <Route path="/analytics/revenue" element={<InsightsPages page="revenue" />} />
        <Route path="/analytics/clicks" element={<InsightsPages page="clicks" />} />
        <Route path="/analytics/journeys" element={<InsightsPages page="journeys" />} />
        <Route path="/analytics/predictions" element={<InsightsPages page="predictions" />} />
        <Route path="/analytics/reachability" element={<InsightsPages page="reachability" />} />
        <Route path="/analytics/sources" element={<InsightsPages page="sources" />} />
        <Route path="/analytics/dashboards" element={<InsightsPages page="dashboards" />} />
        <Route path="/analytics/alerts" element={<AlertsPage />} />
        <Route path="/activity" element={<AuditPage />} />
        <Route path="/team" element={<TeamPage />} />
        <Route path="/settings" element={<SettingsPage />} />
        <Route path="/permissions" element={<PermissionsPage />} />
        <Route path="/audit" element={<AuditPage />} />
        <Route path="*" element={<ComingSoonPage />} />
      </Route>
    </Routes>
  )
}
