package com.staysphere.repository;

import com.staysphere.entity.RoleEntity;
import com.staysphere.enums.Role;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface RoleRepository extends MongoRepository<RoleEntity, Long> {

    Optional<RoleEntity> findByRoleName(Role roleName);
}
