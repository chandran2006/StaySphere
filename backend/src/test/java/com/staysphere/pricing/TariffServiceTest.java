package com.staysphere.pricing;

import com.staysphere.dto.BookingDtos;
import com.staysphere.entity.Room;
import com.staysphere.entity.RoomType;
import com.staysphere.entity.SeasonalTariff;
import com.staysphere.repository.SeasonalTariffRepository;
import com.staysphere.service.TariffService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** Seasonal pricing rules, including a season range that wraps the year end. */
@ExtendWith(MockitoExtension.class)
class TariffServiceTest {

    @Mock
    private SeasonalTariffRepository repository;

    private TariffService tariffService;
    private Room room;

    @BeforeEach
    void setUp() {
        tariffService = new TariffService(repository);
        RoomType type = RoomType.builder()
                .id(1L)
                .typeName("Premium")
                .baseTariff(new BigDecimal("1000.00"))
                .maxCapacity(4)
                .build();
        room = Room.builder()
                .id(10L)
                .roomNumber("601")
                .roomType(type)
                .floorNumber(6)
                .maxCapacity(4)
                .tariff(new BigDecimal("1000.00"))
                .build();
    }

    private SeasonalTariff season(String code, String name, int sm, int sd, int em, int ed,
                                  String multiplier, int order) {
        return SeasonalTariff.builder()
                .seasonCode(code)
                .seasonName(name)
                .startMonth(sm).startDay(sd)
                .endMonth(em).endDay(ed)
                .multiplier(new BigDecimal(multiplier))
                .active(true)
                .displayOrder(order)
                .build();
    }

    private void standardSeasons() {
        when(repository.findByActiveTrueOrderByDisplayOrderAsc()).thenReturn(List.of(
                season("FESTIVAL", "Holiday / Festival Season", 12, 20, 1, 5, "1.75", 10),
                season("WINTER", "Winter Season", 11, 15, 2, 28, "1.20", 20),
                season("SUMMER", "Summer Peak Season", 4, 1, 6, 30, "1.50", 30),
                season("NORMAL", "Normal Season", 1, 1, 12, 31, "1.00", 100)));
    }

    @Test
    void festivalSeasonWrapsTheYearEnd() {
        standardSeasons();
        assertThat(tariffService.resolveSeason(LocalDate.of(2026, 12, 26)))
                .get().extracting(SeasonalTariff::getSeasonCode).isEqualTo("FESTIVAL");
        assertThat(tariffService.resolveSeason(LocalDate.of(2027, 1, 3)))
                .get().extracting(SeasonalTariff::getSeasonCode).isEqualTo("FESTIVAL");
    }

    @Test
    void seasonMultipliersAreConfigurableNotHardCoded() {
        standardSeasons();
        assertThat(tariffService.nightlyRate(new BigDecimal("1000.00"), LocalDate.of(2026, 5, 10)))
                .isEqualByComparingTo("1500.00");
        assertThat(tariffService.nightlyRate(new BigDecimal("1000.00"), LocalDate.of(2026, 12, 26)))
                .isEqualByComparingTo("1750.00");
        assertThat(tariffService.nightlyRate(new BigDecimal("1000.00"), LocalDate.of(2026, 8, 10)))
                .isEqualByComparingTo("1000.00");
    }

    @Test
    void stayCrossingSeasonsIsPricedPerNight() {
        standardSeasons();
        // 2026-03-30 and 2026-03-31 are normal, 2026-04-01 starts summer.
        BookingDtos.TariffQuote quote = tariffService.quote(room,
                LocalDate.of(2026, 3, 30), LocalDate.of(2026, 4, 2));

        assertThat(quote.nights()).isEqualTo(3);
        assertThat(quote.totalAmount()).isEqualByComparingTo("3500.00");
        assertThat(quote.nightlyTariff()).isEqualByComparingTo("1166.67");
        assertThat(quote.seasonCode()).isEqualTo("SUMMER");
    }

    @Test
    void zeroNightStayIsRejected() {
        org.junit.jupiter.api.Assertions.assertThrows(
                com.staysphere.exception.BusinessException.class,
                () -> tariffService.quote(room, LocalDate.of(2026, 5, 10), LocalDate.of(2026, 5, 10)));
    }
}
