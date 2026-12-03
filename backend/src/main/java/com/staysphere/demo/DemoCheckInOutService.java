package com.staysphere.demo;

import com.staysphere.dto.BillingDtos;
import com.staysphere.enums.CheckInStatus;
import com.staysphere.exception.BusinessException;
import com.staysphere.service.CheckInOutService;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Demo-profile CheckInOutService: returns static data, rejects mutations.
 * No database access.
 */
@Service
@Profile("demo")
@Primary
public class DemoCheckInOutService extends CheckInOutService {

    private static final List<BillingDtos.CheckInResponse> CHECK_INS = List.of(
        new BillingDtos.CheckInResponse(1L, 1L, "SS-20241201-0001", "Rahul Sharma",  "101", LocalDateTime.now().minusDays(1), null, "CHECKED_IN",  true),
        new BillingDtos.CheckInResponse(2L, 2L, "SS-20241201-0002", "Divya Prakash", "102", LocalDateTime.now().minusDays(1), null, "CHECKED_IN",  true),
        new BillingDtos.CheckInResponse(3L, 8L, "SS-20241201-0008", "Ananya Reddy",  "103", LocalDateTime.now().minusDays(1), null, "CHECKED_IN",  true),
        new BillingDtos.CheckInResponse(4L, 6L, "SS-20241130-0006", "Sneha Iyer",    "501", LocalDateTime.now().minusDays(2), LocalDateTime.now(), "CHECKED_OUT", true),
        new BillingDtos.CheckInResponse(5L, 7L, "SS-20241130-0007", "Vikram Nair",   "502", LocalDateTime.now().minusDays(2), LocalDateTime.now(), "CHECKED_OUT", true)
    );

    public DemoCheckInOutService() {
        super(null, null, null, null, null, null, null);
    }

    @Override
    public BillingDtos.CheckInResponse checkIn(BillingDtos.CheckInRequest request) {
        throw new BusinessException("Check-in is not available in demo mode");
    }

    @Override
    public BillingDtos.CheckOutResponse checkOut(BillingDtos.CheckOutRequest request) {
        throw new BusinessException("Check-out is not available in demo mode");
    }

    @Override
    public Page<BillingDtos.CheckInResponse> listCheckIns(CheckInStatus status, Pageable pageable) {
        List<BillingDtos.CheckInResponse> filtered = CHECK_INS.stream()
                .filter(c -> status == null || status.name().equals(c.status()))
                .toList();
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), filtered.size());
        List<BillingDtos.CheckInResponse> page = start >= filtered.size() ? List.of() : filtered.subList(start, end);
        return new PageImpl<>(page, pageable, filtered.size());
    }

    @Override
    public List<BillingDtos.CheckInResponse> listCheckOuts() {
        return CHECK_INS.stream().filter(c -> "CHECKED_OUT".equals(c.status())).toList();
    }
}
