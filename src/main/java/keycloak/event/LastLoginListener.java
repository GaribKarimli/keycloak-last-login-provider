package keycloak.event;

import org.keycloak.events.Event;
import org.keycloak.events.EventListenerProvider;
import org.keycloak.events.EventType;
import org.keycloak.events.admin.AdminEvent;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * {@code LastLoginListener} is a Keycloak {@link EventListenerProvider} that
 * intercepts {@link EventType#LOGIN} events and persists the current timestamp
 * as the custom user attribute {@value #LAST_LOGIN_ATTRIBUTE} in ISO-8601 format.
 *
 * <p>The attribute value uses {@link OffsetDateTime#now()} so that the timezone
 * offset of the Keycloak server JVM is included in the stored string, making the
 * value unambiguous regardless of where it is later consumed.
 *
 * <p>This class is instantiated per-request by {@link LastLoginListenerFactory}.
 */
public class LastLoginListener implements EventListenerProvider {

    /** Custom user attribute key written after each successful login. */
    public static final String LAST_LOGIN_ATTRIBUTE = "last-login-date";

    private static final Logger LOG = Logger.getLogger(LastLoginListener.class.getName());
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    /** The active Keycloak session; provided by the factory, never null. */
    private final KeycloakSession session;

    /**
     * Creates a new listener bound to the given {@link KeycloakSession}.
     *
     * @param session the current request-scoped Keycloak session (never {@code null})
     */
    public LastLoginListener(KeycloakSession session) {
        this.session = session;
    }

    // -------------------------------------------------------------------------
    // EventListenerProvider contract
    // -------------------------------------------------------------------------

    /**
     * Handles a user-facing event.  Only {@link EventType#LOGIN} events are
     * processed; all other event types are silently ignored.
     *
     * @param event the event emitted by Keycloak (never {@code null})
     */
    @Override
    public void onEvent(Event event) {
        if (EventType.LOGIN != event.getType()) {
            // We are only interested in successful login events.
            return;
        }

        String userId  = event.getUserId();
        String realmId = event.getRealmId();

        if (userId == null || userId.isBlank()) {
            LOG.warning("LOGIN event received with a null/blank userId — skipping attribute update.");
            return;
        }

        if (realmId == null || realmId.isBlank()) {
            LOG.warning("LOGIN event received with a null/blank realmId — skipping attribute update.");
            return;
        }

        try {
            RealmModel realm = session.realms().getRealm(realmId);
            if (realm == null) {
                LOG.warning(() -> "Realm not found for realmId=%s — skipping attribute update.".formatted(realmId));
                return;
            }

            UserModel user = session.users().getUserById(realm, userId);
            if (user == null) {
                LOG.warning(() -> "User not found for userId=%s in realm=%s — skipping attribute update."
                        .formatted(userId, realmId));
                return;
            }

            String timestamp = OffsetDateTime.now().format(FORMATTER);
            user.setSingleAttribute(LAST_LOGIN_ATTRIBUTE, timestamp);

            LOG.fine(() -> "Updated %s='%s' for user '%s' in realm '%s'."
                    .formatted(LAST_LOGIN_ATTRIBUTE, timestamp, user.getUsername(), realm.getName()));

        } catch (Exception ex) {
            // Log and swallow — event-listener failures must never block the login flow.
            LOG.log(Level.SEVERE,
                    "Unexpected error while updating last-login-date for userId=" + userId, ex);
        }
    }

    /**
     * Handles an admin-initiated event.  Not required for last-login tracking;
     * this implementation is intentionally a no-op.
     *
     * @param adminEvent  the admin event (ignored)
     * @param includeRepresentation whether resource representation is included (ignored)
     */
    @Override
    public void onEvent(AdminEvent adminEvent, boolean includeRepresentation) {
        // No admin-event handling needed for this extension.
    }

    /**
     * Releases any resources held by this provider.
     *
     * <p>This implementation holds no I/O resources beyond the injected
     * {@link KeycloakSession}, which is managed by the Keycloak container itself,
     * so no explicit cleanup is required here.
     */
    @Override
    public void close() {
        // Nothing to release — the KeycloakSession lifecycle is managed externally.
    }
}
