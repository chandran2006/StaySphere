package com.staysphere.config;

import com.staysphere.entity.SequenceCounter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

/**
 * Numeric id allocation for MongoDB documents.
 *
 * <p>Replaces the Oracle sequences ({@code seq_bookings}, {@code seq_rooms}, ...).
 * {@code findAndModify} with {@code $inc} and {@code upsert} is a single atomic
 * server operation, so two concurrent inserts can never receive the same id.</p>
 */
@Component
@Profile("!demo")
@RequiredArgsConstructor
public class MongoIdSequence {

    private static final String COUNTERS = "sequences";

    private final MongoTemplate mongoTemplate;

    public Long nextId(String collection) {
        Query query = Query.query(Criteria.where("_id").is(collection));
        Update update = new Update().inc("value", 1);
        SequenceCounter counter = mongoTemplate.findAndModify(query, update,
                FindAndModifyOptions.options().upsert(true).returnNew(true),
                SequenceCounter.class, COUNTERS);
        return counter == null ? 1L : counter.getValue();
    }
}
