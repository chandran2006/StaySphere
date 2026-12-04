package com.staysphere.repository;

import com.staysphere.entity.SeasonalTariff;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface SeasonalTariffRepository extends MongoRepository<SeasonalTariff, Long> {

    List<SeasonalTariff> findByActiveTrueOrderByDisplayOrderAsc();

    Optional<SeasonalTariff> findBySeasonCode(String seasonCode);
}
