package com.staysphere.repository;

import com.staysphere.entity.RoomType;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface RoomTypeRepository extends MongoRepository<RoomType, Long> {

    Optional<RoomType> findByTypeNameIgnoreCase(String typeName);
}
