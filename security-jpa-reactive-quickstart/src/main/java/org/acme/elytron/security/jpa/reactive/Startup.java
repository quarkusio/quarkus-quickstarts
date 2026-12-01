package org.acme.elytron.security.jpa.reactive;

import jakarta.enterprise.event.Observes;
import jakarta.inject.Singleton;

import io.quarkus.hibernate.reactive.panache.Panache;
import io.quarkus.runtime.StartupEvent;
import io.quarkus.vertx.VertxContextSupport;

@Singleton
public class Startup {
    public void loadUsers(@Observes StartupEvent evt) throws Throwable {
        // This initialization is only for testing and must be removed before using this code in production.
        // Wait for the reactive transaction to finish before accepting requests.
        VertxContextSupport.subscribeAndAwait(() -> Panache.withTransaction(() -> User.deleteAll()
                .chain(() -> User.add("admin", "admin", "admin"))));
    }
}
