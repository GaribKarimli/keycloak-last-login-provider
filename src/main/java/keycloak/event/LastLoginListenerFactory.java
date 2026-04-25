package keycloak.event;

import org.keycloak.Config;
import org.keycloak.events.EventListenerProvider;
import org.keycloak.events.EventListenerProviderFactory;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;

/**
 * {@code LastLoginListenerFactory} is the Keycloak SPI factory responsible for
 * creating and configuring instances of {@link LastLoginListener}.
 *
 * <p>Keycloak discovers this factory via the Java {@link java.util.ServiceLoader}
 * mechanism using the file at:
 * {@code META-INF/services/org.keycloak.events.EventListenerProviderFactory}.
 *
 * <h2>Deployment</h2>
 * <ol>
 *   <li>Build the JAR: {@code mvn clean package}</li>
 *   <li>Copy the JAR to {@code $KEYCLOAK_HOME/providers/}</li>
 *   <li>Run {@code $KEYCLOAK_HOME/bin/kc.sh build} to register the provider.</li>
 *   <li>In the Keycloak Admin Console, navigate to
 *       <em>Realm Settings → Events → Event listeners</em> and add
 *       {@value #PROVIDER_ID}.</li>
 * </ol>
 */
public class LastLoginListenerFactory implements EventListenerProviderFactory {

    /**
     * Unique identifier of this provider within the Keycloak event-listener SPI.
     * This value must match what is configured in the Admin Console.
     */
    public static final String PROVIDER_ID = "last-login-extension";

    // -------------------------------------------------------------------------
    // EventListenerProviderFactory contract
    // -------------------------------------------------------------------------

    /**
     * Returns the unique provider ID used to reference this factory inside
     * Keycloak's SPI registry and the Admin Console.
     *
     * @return {@value #PROVIDER_ID}
     */
    @Override
    public String getId() {
        return PROVIDER_ID;
    }

    /**
     * Creates a new {@link LastLoginListener} for the given session.
     *
     * <p>A fresh listener is created per Keycloak request/session; this method
     * is called by the Keycloak container on every event dispatch cycle.
     *
     * @param session the current request-scoped {@link KeycloakSession} (never {@code null})
     * @return a fully initialised {@link LastLoginListener}
     */
    @Override
    public EventListenerProvider create(KeycloakSession session) {
        return new LastLoginListener(session);
    }

    /**
     * Performs one-time initialisation of this factory when Keycloak starts.
     *
     * <p>No external configuration is required for this provider; the method
     * is intentionally a no-op.
     *
     * @param config the scoped configuration for this provider (unused)
     */
    @Override
    public void init(Config.Scope config) {
        // No configuration parameters required.
    }

    /**
     * Called after all factories have been initialised, giving them a chance to
     * perform cross-factory setup.  Not needed here.
     *
     * @param factory the global {@link KeycloakSessionFactory} (unused)
     */
    @Override
    public void postInit(KeycloakSessionFactory factory) {
        // No cross-factory initialization needed.
    }

    /**
     * Releases resources held by this factory on Keycloak shutdown.
     *
     * <p>This factory holds no resources beyond those managed by the Keycloak
     * container itself, so no cleanup is required.
     */
    @Override
    public void close() {
        // Nothing to release.
    }
}
