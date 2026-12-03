package com.staysphere.service;

import com.staysphere.dto.BookingDtos;
import com.staysphere.entity.Room;
import com.staysphere.entity.SeasonalTariff;
import com.staysphere.repository.SeasonalTariffRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Owns seasonal pricing in the Java layer.
 *
 * <p>Rules live in SEASONAL_TARIFFS so they are configurable. The same rules are
 * implemented by PL/SQL function CALCULATE_SEASONAL_TARIFF for database-side callers
 * (Oracle Forms, batch jobs); neither layer hard-codes multipliers.</p>
 */
@Service
@Profile("!demo")
@RequiredArgsConstructor
public class TariffService {

    private final SeasonalTariffRepository seasonalTariffRepository;

    protected TariffService() {
        this.seasonalTariffRepository = null;
    }
    /** Season ranges may wrap the year end (e.g. Dec 20 - Jan 2). Lower displayOrder wins. */
    @Transactional(readOnly = true)
    public Optional<SeasonalTariff> resolveSeason(LocalDate date) {
        int mmdd = date.getMonthValue() * 100 + date.getDayOfMonth();
        List<SeasonalTariff> seasons = seasonalTariffRepository.findByActiveTrueOrderByDisplayOrderAsc();
        return seasons.stream()
                .filter(s -> isWithin(mmdd, s))
                .min(Comparator.comparing(SeasonalTariff::getDisplayOrder));
    }

    private boolean isWithin(int mmdd, SeasonalTariff s) {
        int start = s.getStartMonth() * 100 + s.getStartDay();
        int end = s.getEndMonth() * 100 + s.getEndDay();
        if (start <= end) {
            return mmdd >= start && mmdd <= end;
        }
        // Wrapped range, e.g. 1220 .. 0102
        return mmdd >= start || mmdd <= end;
    }

    /**
     * Nightly rate for a room on a given date: room tariff x season multiplier.
     * Booking rows store this number as a snapshot.
     */
    @Transactional(readOnly = true)
    public BigDecimal nightlyRate(BigDecimal baseTariff, LocalDate date) {
        BigDecimal multiplier = resolveSeason(date)
                .map(SeasonalTariff::getMultiplier)
                .orElse(BigDecimal.ONE);
        return baseTariff.multiply(multiplier).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Quote for a stay. When the stay crosses seasons each night is priced on its
     * own date; the booking stores the average nightly rate that produces the total.
     */
    @Transactional(readOnly = true)
    public BookingDtos.TariffQuote quote(Room room, LocalDate checkIn, LocalDate checkOut) {
        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        if (nights <= 0) {
            throw new com.staysphere.exception.BusinessException("Check-out must be after check-in");
        }
        BigDecimal total = BigDecimal.ZERO;
        SeasonalTariff dominant = null;
        for (int i = 0; i < nights; i++) {
            LocalDate night = checkIn.plusDays(i);
            Optional<SeasonalTariff> season = resolveSeason(night);
            BigDecimal multiplier = season.map(SeasonalTariff::getMultiplier).orElse(BigDecimal.ONE);
            if (season.isPresent() && (dominant == null
                    || season.get().getMultiplier().compareTo(dominant.getMultiplier()) > 0)) {
                dominant = season.get();
            }
            total = total.add(room.getTariff().multiply(multiplier));
        }
        total = total.setScale(2, RoundingMode.HALF_UP);
        BigDecimal avgNightly = total.divide(BigDecimal.valueOf(nights), 2, RoundingMode.HALF_UP);

        BigDecimal multiplier = dominant == null ? BigDecimal.ONE : dominant.getMultiplier();
        return new BookingDtos.TariffQuote(
                room.getId(),
                room.getRoomType().getTypeName(),
                room.getTariff(),
                dominant == null ? "NORMAL" : dominant.getSeasonCode(),
                dominant == null ? "Normal Season" : dominant.getSeasonName(),
                multiplier,
                avgNightly,
                (int) nights,
                total);
    }

    @Transactional(readOnly = true)
    public List<SeasonalTariff> allSeasons() {
        return seasonalTariffRepository.findByActiveTrueOrderByDisplayOrderAsc();
    }
}
