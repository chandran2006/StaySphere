package com.staysphere.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.time.LocalDateTime;

/**
 * Single-use password reset token (collection {@code password_reset_tokens}).
 *
 * <p>Only the SHA-256 hash of the token is stored, so a database dump cannot be
 * used to reset an account. {@code expiresAt} also carries a TTL index, so used
 * and abandoned tokens are removed by MongoDB itself.</p>
 */
@Document(collection = "password_reset_tokens")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PasswordResetToken {

    /** SHA-256 hex digest of the token that was emailed/shown to the user. */
    @Id
    private String tokenHash;

    private Long userId;

    private String username;

    private Instant expiresAt;

    private LocalDateTime createdAt;
}
