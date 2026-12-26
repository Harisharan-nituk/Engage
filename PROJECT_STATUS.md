# Project status

## Current architecture

- Modular monolith backend in `backend/` (`com.engage`)
- React application shell in `frontend/`
- Native iOS SDK in `sdks/ios` and native Android SDK in `sdks/android`
- MongoDB as the primary database
- JWT access tokens and rotating refresh tokens
- Organization-level tenant isolation through `tenantId`

## Completed features

- Organization registration and default sandbox workspace
- Login, refresh, logout, current-session APIs, password-reset email when the email channel is ready, and optional authenticator login
- Role catalog and permission checks
- Workspace create and switch
- Team invitations, member listing, role updates, and member disable
- Invitation email when the email channel is ready
- Audit log listing
- Customer profile create, update, search, import, and Customer 360
- Deterministic identity resolution for external ID, email, phone, and anonymous ID
- Identity conflict recording and manual merge or keep-separate resolution
- Custom and calculated attributes from stored events
- Event ingestion, batch ingest, warehouse-style event import, idempotent event IDs, and event listing
- Customer 360 event history from stored events
- Audience segments with profile and event rules
- Segment evaluation, membership listing, and Customer 360 segment names
- Audience destinations that hash segment emails and sync only when the destination accepts the payload
- Campaign drafts targeted at a segment, approval when the organization requires it, holdout assignment, consent filtering, publish, stop, clone, and test send
- One-time, triggered, periodic, and geofence campaigns, A/B variant B, conversion goals, send-time queue, locale copy, coupon pools, and in-app display types
- Drag-and-drop campaign visual editor that stores content blocks and composes the campaign body
- Customer 360 campaign history for published campaigns whose segment currently includes the customer
- Channel settings and delivery adapters for SMTP, SendGrid, Twilio, FCM, APNS, Meta WhatsApp, in-app, web push, cards, on-site, and RCS
- Delivery logs that store SENT, FAILED, or SKIPPED from the provider or local inbox
- Open and click tracking, unsubscribe, and preference-center links on email
- Suppressions from manual entries and provider bounce, complaint, or unsubscribe feedback
- In-app inbox, content cards, and on-site messages stored by internal adapters
- Journey definitions with an entry segment and wait, campaign, event, and condition steps
- Drag-and-drop journey visual editor that stores ordered steps on a draft journey
- Journey execution that enrolls current entry-segment members, sends campaign steps when the channel is ready, and advances wait and event steps from stored time and events
- Customer, campaign, funnel, user path, cohort, retention, RFM, prediction, reachability, source, revenue, click-destination, journey, dashboard, and alert analytics computed from stored records
- Message templates, personalization previews, website placements, and a copy assistant that drafts from stored templates
- Catalog items, ranked recommendations, similar items, and frequently bought together from stored catalog interactions
- Consent records, subscription groups, and frequency caps
- Transactional messages and Inform sends that are marked sent only when the provider or inbox accepts them
- Surveys with averages and NPS from stored scores
- API keys, browser SDK, and native iOS and Android SDKs for identify, event ingest, devices, push tokens, inbox, cards, on-site messages, and placements
- Privacy export and erase, customer and event data exports, inbound message events, and IP allowlisting
- React screens for the modules above

## Pending features

- Hosted generative copy and a trained model service
- Native warehouse connectors such as Snowflake or BigQuery
- SSO / SAML
- iOS SDK packaging into an XCFramework or sample iPhone app, which needs Xcode
- Android SDK packaging as an AAR library and sample APK, which needs the Android SDK

## Known limitations

- Invitation and password-reset email are sent only when the email channel is ready
- Docker is not installed on the current machine; local MongoDB is used directly
- Testcontainers is not used yet because Docker is unavailable
- Login rate limiting is in-memory and single-node
- Redis and Kafka are not introduced
- Events stored during an identity conflict stay unattached until the conflict is merged
- Segment evaluation currently scans active profiles in the organization
- Analytics currently load stored events for the organization into memory
- Predictions, ranked recommendations, and copy drafts use stored records rather than a hosted model
- Push and web push send only when the customer has a stored device token or subscription
- External providers such as SendGrid, Twilio, FCM, APNS, Meta, and RCS fail honestly when credentials or network access are invalid
- Audience destinations without an endpoint export hashed emails locally and are not marked synced with a provider
- The iOS SDK compiles and was exercised on macOS because Command Line Tools are present
- Device-app packaging was requested on 25 Dec 2026. Xcode is not installed: `xcodebuild` reports that the active developer directory is Command Line Tools, and `iphoneos` / `iphonesimulator` SDKs cannot be located. No XCFramework, sample iPhone app, or iOS simulator build was produced. Xcode was not installed because that needs an administrator password.
- The Android SDK compiles and was exercised on the JVM
- Android library packaging was not attempted: `ANDROID_HOME` and `ANDROID_SDK_ROOT` are unset, and `sdkmanager` and `adb` are not on this machine. No AAR or sample APK was produced. The Android SDK was not installed because that needs an administrator password.
- Native push receive in a device app still depends on APNs or FCM in the host app; the SDK stores the token and records Push Received when the host forwards the payload
- Live APNs or FCM delivery was not claimed. That still needs provider credentials and a device app

## Next steps

1. Connect a hosted model only if generative copy or trained recommendations are required and a provider is chosen
2. Add native warehouse connectors if file and JSON import are not enough and a warehouse is chosen
3. Add SSO / SAML after an identity provider is chosen
4. Package the iOS SDK for an app after Xcode is installed by the user
5. Package the Android library and sample app after the Android SDK is installed by the user
