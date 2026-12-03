package com.staysphere.repository;

import com.staysphere.entity.SeasonalTariff;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SeasonalTariffRepository extends JpaRepository<SeasonalTariff, Long> {
    List<SeasonalTariff> findByActiveTrueOrderByDisplayOrderAsc();
    Optional<SeasonalTariff> findBySeasonCode(String seasonCode);
}
