package com.staysphere.config;

import com.staysphere.entity.Bill;
import com.staysphere.entity.BillLine;
import com.staysphere.entity.PersistableDocument;
import com.staysphere.entity.PurchaseOrder;
import com.staysphere.entity.PurchaseOrderLine;
import lombok.RequiredArgsConstructor;

import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Profile;
import org.springframework.data.mongodb.core.mapping.event.BeforeConvertCallback;
import org.springframework.stereotype.Component;

/**
 * Persistence hook for every StaySphere document.
 *
 * <p>Replaces JPA's {@code @PrePersist}/{@code @PreUpdate} plus
 * {@code @GeneratedValue}: before a document is converted for writing it receives
 * the next numeric id (only when it is new) and runs its own
 * {@link PersistableDocument#beforeSave()} defaults.</p>
 */
@Component
@Profile("!demo")
@RequiredArgsConstructor
public class MongoLifecycleCallbacks implements BeforeConvertCallback<Object> {

    /**
     * Resolved lazily: the id sequence itself uses the MongoTemplate, and the
     * template depends on this converter callback (a direct reference would form
     * a bean cycle at startup).
     */
    private final ObjectProvider<MongoIdSequence> idSequence;

    @Override
    public Object onBeforeConvert(Object entity, String collection) {
        if (entity instanceof PersistableDocument document) {
            if (document.getId() == null) {
                document.setId(idSequence.getObject().nextId(collection));
            }
            document.beforeSave();
            if (entity instanceof Bill bill) {
                assignBillLineIds(bill.getLines(), collection + "_lines");
            } else if (entity instanceof PurchaseOrder order) {
                assignOrderLineIds(order.getLines(), collection + "_lines");
            }
        }
        return entity;
    }

    private void assignBillLineIds(List<BillLine> lines, String counter) {
        MongoIdSequence sequence = idSequence.getObject();
        for (BillLine line : lines) {
            if (line.getId() == null) {
                line.setId(sequence.nextId(counter));
            }
        }
    }

    private void assignOrderLineIds(List<PurchaseOrderLine> lines, String counter) {
        MongoIdSequence sequence = idSequence.getObject();
        for (PurchaseOrderLine line : lines) {
            if (line.getId() == null) {
                line.setId(sequence.nextId(counter));
            }
        }
    }
}
