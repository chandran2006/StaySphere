package com.staysphere.entity;

import com.staysphere.enums.PaymentMethod;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Recorded payment against a bill (collection {@code payments}). No card data is ever stored. */
@Document(collection = "payments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payment implements PersistableDocument {

    @Id
    private Long id;

    @DBRef
    private Bill bill;

    private BigDecimal amount;

    private PaymentMethod method;

    private String referenceNo;

    private LocalDateTime paidAt;

    @DBRef
    private User receivedBy;

    private String notes;

    @Override
    public void beforeSave() {
        if (paidAt == null) {
            paidAt = LocalDateTime.now();
        }
    }
}
