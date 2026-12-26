# Engage

Engage is a multi-tenant customer engagement platform. This repository contains foundation, customer data, events, segments, campaigns, journeys, channels, delivery, analytics, templates, personalization, catalog recommendations, consent, transactional and Inform messaging, surveys, suppressions, coupons, privacy tools, API keys, native mobile SDKs, and drag-and-drop campaign and journey editors.

Publishing a campaign records the audience and sends when the channel is ready. A message is marked sent only when the provider or the in-app store accepts it. Analytics screens show only counts derived from stored profiles, events, campaigns, deliveries, and engagement records.

## Stack

- Java 21
- Spring Boot 3.5
- MongoDB
- React, TypeScript, Vite, Tailwind CSS

PostgreSQL is not used. MongoDB is the system of record.

## Prerequisites

- Java 21
- Maven 3.9+
- Node.js 22+
- MongoDB running on `localhost:27017`

Docker is optional. A `docker-compose.yml` file is included for environments where Docker is available.

## Local configuration

Copy `.env.example` and set a JWT secret of at least 32 characters.

```bash
export JAVA_HOME=/path/to/jdk-21
export ENGAGE_MONGODB_URI=mongodb://localhost:27017/engage
export ENGAGE_JWT_SECRET=replace-with-a-long-random-secret-at-least-32-chars
```

The `dev` profile can start with a local-only default secret. Production must set `ENGAGE_JWT_SECRET` and `ENGAGE_MONGODB_URI`.

## Run the backend

```bash
cd backend
mvn spring-boot:run
```

Health check: [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)

API docs: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)

## Run the frontend

```bash
cd frontend
npm install
npm run dev
```

Open [http://localhost:5173](http://localhost:5173).

The browser SDK is served at [http://localhost:5173/engage-sdk.js](http://localhost:5173/engage-sdk.js).

Native SDKs live in `sdks/ios` and `sdks/android`. They identify a customer, track events, register a push token, read the inbox, and record a received push payload through `/api/v1/sdk/*`.

```bash
cd sdks/ios
swift run EngageSDKCheck http://localhost:8080 <apiKey> customer@shop.test

javac -d /tmp/engage-android-sdk sdks/android/src/main/java/com/engage/sdk/*.java
java -cp /tmp/engage-android-sdk com.engage.sdk.EngageSdkCheck http://localhost:8080 <apiKey> customer@shop.test
```

The campaign and journey visual editors are at `/campaigns/editor` and `/journeys/editor`. They save drafts through the campaign and journey APIs.

## Tests

Backend tests use the local MongoDB database `engage_test`.

```bash
cd backend
mvn test
```

## Build

```bash
cd backend
mvn clean package

cd ../frontend
npm run build
```

## Authentication

1. `POST /api/v1/auth/register` creates an organization, a default sandbox workspace, and the first organization administrator.
2. `POST /api/v1/auth/login` returns an access token and a refresh token. If authenticator login is enabled, include `totpCode`.
3. Send `Authorization: Bearer <accessToken>` on protected APIs.
4. `POST /api/v1/auth/refresh` rotates the refresh token.
5. `POST /api/v1/auth/logout` revokes the refresh token.
6. `POST /api/v1/auth/password-reset` requests a reset email when the email channel is ready.

Invitation email is sent only when the email channel is ready. Creating an invitation still returns a one-time token.

## Current APIs

- Auth, organization, workspace, team, roles, and audit logs
- Customers, identity conflicts, custom attributes, calculated attributes, import, privacy export and erase
- Events, batch ingest, and event import
- Segments, membership, and audience destinations
- Campaigns including clone, test send, stop, triggered, periodic, geofence, A/B, conversion, coupons, locale copy, draft edit, and a drag-and-drop visual editor
- Journeys with publish, execute, enrollments, draft edit, analytics, and a drag-and-drop visual editor
- Channels for email, SMS, push, WhatsApp, in-app, web push, cards, on-site, and RCS
- Templates, personalization, website placements, copy drafts, catalog, recommendations, similar items, and frequently bought together
- Consent, subscription groups, suppressions, provider feedback, frequency caps, and quiet hours
- Transactional messages, Inform send, inbound messages, surveys, webhooks, coupons, alerts, and data exports
- Tracking pixels, click redirects, unsubscribe, and preference center
- SDK collection APIs, API keys, browser SDK, and native iOS and Android SDKs
- Analytics for customers, campaigns, funnels, paths, cohorts, retention, RFM, predictions, reachability, sources, revenue, clicks, journeys, and dashboards

Segment membership is computed from stored customer profiles and events. A segment with no matching records has a member count of zero.

Channel settings store provider details and credentials for the current organization. Credentials are encrypted and never returned by the API. A channel is ready to send when it is configured, enabled, and has the required provider fields.

Identity resolution matches `externalId`, then `email`, `phone`, and `anonymousId`. If those identifiers point at different profiles, the API records an identity conflict and does not merge the profiles automatically.

## Docker

When Docker is installed:

```bash
export ENGAGE_JWT_SECRET=replace-with-a-long-random-secret-at-least-32-chars
docker compose up --build
```
