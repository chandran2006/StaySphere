package com.staysphere.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.MongoTransactionManager;

/**
 * Transaction support for MongoDB.
 *
 * <p>Multi-document transactions need a replica set with transaction support.
 * Atlas M0 free clusters do not offer them, so the application is guarded by
 * atomic single-document operations and the lease locks in
 * {@code document_locks}. On a tier that supports transactions set
 * {@code staysphere.mongodb.transactions-enabled=true} to additionally wrap each
 * {@code @Transactional} service method.</p>
 */
@Configuration
@Profile("!demo")
public class MongoConfig {

    @Bean
    @ConditionalOnProperty(name = "staysphere.mongodb.transactions-enabled", havingValue = "true")
    public MongoTransactionManager mongoTransactionManager(MongoDatabaseFactory databaseFactory) {
        return new MongoTransactionManager(databaseFactory);
    }
}
