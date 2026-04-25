# Keycloak Last Login Event Listener

A lightweight **Keycloak Server SPI** extension that automatically records the last successful login date of every user as a custom user attribute in **ISO-8601** format.

---

## Table of Contents

- [Overview](#overview)
- [How It Works](#how-it-works)
- [Project Structure](#project-structure)
- [Prerequisites](#prerequisites)
- [Configuration](#configuration)
- [Build](#build)
- [Deployment](#deployment)
- [Enabling the Listener in Keycloak](#enabling-the-listener-in-keycloak)
- [Verifying the Attribute](#verifying-the-attribute)
- [Customisation](#customisation)
- [Compatibility](#compatibility)
- [License](#license)

---

## Overview

| Property | Value |
|---|---|
| **Group ID** | `keycloak.event` |
| **Artifact ID** | `keycloak-last-login-event` |
| **Version** | `1.0.0` |
| **Provider ID** | `last-login-extension` |
| **User Attribute** | `last-login-date` |
| **Timestamp Format** | ISO-8601 with UTC offset (e.g. `2026-04-25T21:52:40+04:00`) |

---

## How It Works

```
User logs in
     │
     ▼
Keycloak fires LOGIN event
     │
     ▼
LastLoginListener.onEvent()
     │
     ├─► Validates userId & realmId
     ├─► Looks up RealmModel
     ├─► Looks up UserModel
     └─► Calls user.setSingleAttribute("last-login-date", OffsetDateTime.now())
```

1. `LastLoginListenerFactory` is discovered by Keycloak at startup via the Java `ServiceLoader` mechanism.
2. For every request, Keycloak calls `factory.create(session)` to obtain a fresh `LastLoginListener`.
3. On a successful `LOGIN` event the listener resolves the `UserModel` and writes the current timestamp to the `last-login-date` attribute.
4. All other event types (logout, token refresh, admin events, etc.) are ignored.
5. Any exception is caught, logged, and swallowed so the login flow is **never interrupted**.

---

## Project Structure

```
keycloak-last-login-event-listener/
├── pom.xml                                          # Maven build descriptor
└── src/
    └── main/
        ├── java/
        │   └── keycloak/event/
        │       ├── LastLoginListener.java            # EventListenerProvider implementation
        │       └── LastLoginListenerFactory.java     # EventListenerProviderFactory implementation
        └── resources/
            └── META-INF/
                └── services/
                    └── org.keycloak.events.EventListenerProviderFactory   # ServiceLoader registration
```

---

## Prerequisites

| Requirement | Minimum Version |
|---|---|
| Java JDK | 21 |
| Apache Maven | 3.9+ |
| Keycloak Server | 25.x (adjust `<keycloak.version>` in `pom.xml` for other versions) |

---

## Configuration

The only configuration required before building is ensuring the **Keycloak version** in `pom.xml` matches your server:

```xml
<!-- pom.xml -->
<properties>
    <keycloak.version>26.0.2</keycloak.version>  <!-- ← change this to match your server -->
</properties>
```

> [!IMPORTANT]
> The three Keycloak dependencies (`keycloak-server-spi`, `keycloak-server-spi-private`, `keycloak-services`) are declared with `<scope>provided</scope>` and are **not** bundled in the JAR. They are supplied at runtime by the Keycloak server.

---

## Build

```bash
# Clone / open the project, then run:
mvn clean package
```

The output JAR will be located at:

```
target/keycloak-last-login-event-1.0.0.jar
```

---

## Deployment

### Step 1 — Copy the JAR

```bash
cp target/keycloak-last-login-event-1.0.0.jar $KEYCLOAK_HOME/providers/
```

> On Windows, replace `$KEYCLOAK_HOME` with the actual Keycloak installation path,  
> e.g. `C:\keycloak\providers\`.

### Step 2 — Rebuild the Keycloak provider registry

Keycloak must index new providers before starting:

```bash
# Linux / macOS
$KEYCLOAK_HOME/bin/kc.sh build

# Windows
%KEYCLOAK_HOME%\bin\kc.bat build
```

### Step 3 — Start Keycloak

```bash
# Linux / macOS
$KEYCLOAK_HOME/bin/kc.sh start

# Windows
%KEYCLOAK_HOME%\bin\kc.bat start
```

### Docker / Container deployment

If you run Keycloak in Docker, mount or copy the JAR into the container's `/opt/keycloak/providers/` directory, then rebuild:

```dockerfile
# Example Dockerfile extension
FROM quay.io/keycloak/keycloak:26.0.2

COPY target/keycloak-last-login-event-1.0.0.jar /opt/keycloak/providers/

RUN /opt/keycloak/bin/kc.sh build
```

---

## Enabling the Listener in Keycloak

After deployment, activate the listener for each realm where you need it:

1. Open the **Keycloak Admin Console**.
2. Select the target **Realm**.
3. Navigate to **Realm Settings → Events**.
4. Under **Event listeners**, click **Add**.
5. Select **`last-login-extension`** from the list.
6. Click **Save**.

> [!TIP]
> The listener must be enabled **per realm**. Repeat for every realm where you want last-login tracking.

---

## Verifying the Attribute

After a user logs in, you can confirm the attribute was written:

### Via Admin Console

1. Go to **Users → [select user] → Attributes**.
2. Look for the key `last-login-date` with a value like `2026-04-25T21:52:40+04:00`.

### Via Admin REST API

```bash
curl -s \
  -H "Authorization: Bearer <admin-token>" \
  "https://<keycloak-host>/admin/realms/<realm>/users/<user-id>" \
  | jq '.attributes["last-login-date"]'
```

Expected output:

```json
["2026-04-25T21:52:40+04:00"]
```

---

## Customisation

| What to change | Where |
|---|---|
| Attribute name | `LastLoginListener.LAST_LOGIN_ATTRIBUTE` constant |
| Provider ID | `LastLoginListenerFactory.PROVIDER_ID` constant |
| Timestamp format | `LastLoginListener.FORMATTER` — replace `DateTimeFormatter.ISO_OFFSET_DATE_TIME` with any custom formatter |
| Keycloak version | `<keycloak.version>` property in `pom.xml` |

---

## Compatibility

| Keycloak Version | Status |
|---|---|
| 25.x | ✅ Tested target |
| 24.x | ⚠️ Should work — update `<keycloak.version>` and verify SPI API compatibility |
| 23.x and below | ❌ Not guaranteed — `KeycloakSession` API differences may apply |

---

## License

This project is provided as-is for educational and integration purposes. Adapt freely for your own Keycloak deployments.
