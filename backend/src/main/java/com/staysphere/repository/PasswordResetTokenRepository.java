package com.staysphere.repository;

import com.staysphere.entity.PasswordResetToken;
import org.springframework.data.mongodb.repository.MongoRepository;

/** Reset tokens are looked up by their hash; all tokens of a user are replaced on request. */
public interface PasswordResetTokenRepository extends MongoRepository<PasswordResetToken, String> {

    void deleteByUserId(Long userId);
}
