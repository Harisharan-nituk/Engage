export type NavItem = {
  label: string
  path: string
  ready: boolean
}

export type NavGroup = {
  title: string
  items: NavItem[]
}

export const NAV_GROUPS: NavGroup[] = [
  {
    title: 'Overview',
    items: [
      { label: 'Dashboard', path: '/', ready: true },
      { label: 'Activity', path: '/activity', ready: true },
    ],
  },
  {
    title: 'Customer data',
    items: [
      { label: 'Customer profiles', path: '/customers', ready: true },
      { label: 'Calculated attributes', path: '/calculated-attributes', ready: true },
      { label: 'Events', path: '/events', ready: true },
      { label: 'Audience segments', path: '/segments', ready: true },
      { label: 'Audience destinations', path: '/audience-destinations', ready: true },
      { label: 'Customer analytics', path: '/customer-analytics', ready: true },
    ],
  },
  {
    title: 'Engagement',
    items: [
      { label: 'Campaigns', path: '/campaigns', ready: true },
      { label: 'Campaign editor', path: '/campaigns/editor', ready: true },
      { label: 'Journeys', path: '/journeys', ready: true },
      { label: 'Journey editor', path: '/journeys/editor', ready: true },
      { label: 'Templates', path: '/templates', ready: true },
      { label: 'Personalization', path: '/personalization', ready: true },
      { label: 'Website placements', path: '/placements', ready: true },
      { label: 'Copy assistant', path: '/copy', ready: true },
      { label: 'Transactional', path: '/transactional', ready: true },
      { label: 'Inform', path: '/inform', ready: true },
      { label: 'Catalog', path: '/catalog', ready: true },
      { label: 'Coupons', path: '/coupons', ready: true },
      { label: 'In-app inbox', path: '/inbox', ready: true },
      { label: 'Content cards', path: '/cards', ready: true },
      { label: 'On-site messages', path: '/onsite', ready: true },
      { label: 'Surveys', path: '/surveys', ready: true },
    ],
  },
  {
    title: 'Channels',
    items: [
      { label: 'Push', path: '/channels/push', ready: true },
      { label: 'Email', path: '/channels/email', ready: true },
      { label: 'SMS', path: '/channels/sms', ready: true },
      { label: 'WhatsApp', path: '/channels/whatsapp', ready: true },
      { label: 'In-app', path: '/channels/in-app', ready: true },
      { label: 'Web push', path: '/channels/web-push', ready: true },
      { label: 'Cards', path: '/channels/cards', ready: true },
      { label: 'On-site', path: '/channels/on-site', ready: true },
      { label: 'RCS', path: '/channels/rcs', ready: true },
    ],
  },
  {
    title: 'Analytics',
    items: [
      { label: 'Campaign analytics', path: '/analytics/campaigns', ready: true },
      { label: 'Funnel analysis', path: '/analytics/funnels', ready: true },
      { label: 'User path analysis', path: '/analytics/paths', ready: true },
      { label: 'Cohort analysis', path: '/analytics/cohorts', ready: true },
      { label: 'Retention', path: '/analytics/retention', ready: true },
      { label: 'RFM', path: '/analytics/rfm', ready: true },
      { label: 'Revenue', path: '/analytics/revenue', ready: true },
      { label: 'Click destinations', path: '/analytics/clicks', ready: true },
      { label: 'Journey analytics', path: '/analytics/journeys', ready: true },
      { label: 'Predictions', path: '/analytics/predictions', ready: true },
      { label: 'Reachability', path: '/analytics/reachability', ready: true },
      { label: 'Sources and uninstalls', path: '/analytics/sources', ready: true },
      { label: 'Dashboards', path: '/analytics/dashboards', ready: true },
      { label: 'Alerts', path: '/analytics/alerts', ready: true },
    ],
  },
  {
    title: 'Administration',
    items: [
      { label: 'Organization', path: '/settings', ready: true },
      { label: 'Team', path: '/team', ready: true },
      { label: 'Permissions', path: '/permissions', ready: true },
      { label: 'Consent', path: '/consent', ready: true },
      { label: 'Suppressions', path: '/suppressions', ready: true },
      { label: 'Provider feedback', path: '/feedback', ready: true },
      { label: 'Inbound messages', path: '/inbound', ready: true },
      { label: 'Subscription groups', path: '/subscriptions', ready: true },
      { label: 'Data exports', path: '/exports', ready: true },
      { label: 'Developer portal', path: '/developer', ready: true },
      { label: 'Webhooks', path: '/webhooks', ready: true },
      { label: 'Audit logs', path: '/audit', ready: true },
    ],
  },
]
