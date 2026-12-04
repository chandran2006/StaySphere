package com.staysphere.repository;

import com.staysphere.entity.Room;
import com.staysphere.enums.RoomStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface RoomRepository extends MongoRepository<Room, Long>,
        DocumentSearchOperations, DocumentAnalyticsOperations, DocumentLockOperations {

    Optional<Room> findByRoomNumber(String roomNumber);

    boolean existsByRoomNumber(String roomNumber);

    long countByStatus(RoomStatus status);

    List<Room> findByStatusIn(List<RoomStatus> statuses);
}
