package com.staysphere.demo;

import com.staysphere.dto.BillingDtos;
import com.staysphere.dto.BookingDtos;
import com.staysphere.dto.GuestDtos;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.service.GuestService;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@Profile("demo")
@Primary
public class DemoGuestService extends GuestService {

    public DemoGuestService() {
        super(null, null, null, null, null);
    }

    @Override
    public Page<GuestDtos.GuestResponse> search(String query, Boolean active, Pageable pageable) {
        List<GuestDtos.GuestResponse> filtered = DemoDataStore.GUESTS.stream()
                .filter(g -> active == null || g.active() == active)
                .filter(g -> query == null || query.isBlank()
                        || g.fullName().toLowerCase().contains(query.toLowerCase())
                        || g.email().toLowerCase().contains(query.toLowerCase())
                        || g.phone().contains(query))
                .toList();
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), filtered.size());
        List<GuestDtos.GuestResponse> page = start >= filtered.size() ? List.of() : filtered.subList(start, end);
        return new PageImpl<>(page, pageable, filtered.size());
    }

    @Override
    public GuestDtos.GuestResponse get(Long id) {
        return DemoDataStore.GUESTS.stream().filter(g -> g.id().equals(id)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Guest not found: " + id));
    }

    @Override
    public GuestDtos.GuestDetailResponse detail(Long id) {
        GuestDtos.GuestResponse g = get(id);
        return new GuestDtos.GuestDetailResponse(g, 3L, 1L, new BigDecimal("18900.00"));
    }

    @Override
    public GuestDtos.GuestResponse create(GuestDtos.GuestRequest request) {
        throw new com.staysphere.exception.BusinessException("Guest creation is not available in demo mode");
    }

    @Override
    public GuestDtos.GuestResponse update(Long id, GuestDtos.GuestRequest request) {
        throw new com.staysphere.exception.BusinessException("Guest update is not available in demo mode");
    }

    @Override
    public void deactivate(Long id) {
        throw new com.staysphere.exception.BusinessException("Guest deactivation is not available in demo mode");
    }

    @Override
    public List<BookingDtos.BookingResponse> bookings(Long guestId) {
        LocalDate today = LocalDate.now();
        return DemoDataStore.bookings(today).stream()
                .filter(b -> b.guestId().equals(guestId)).toList();
    }

    @Override
    public List<BillingDtos.BillResponse> bills(Long guestId) {
        return List.of();
    }
}
