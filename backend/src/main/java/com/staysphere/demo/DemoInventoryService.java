package com.staysphere.demo;

import com.staysphere.dto.InventoryDtos;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.service.InventoryService;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
@Profile("demo")
@Primary
public class DemoInventoryService extends InventoryService {

    public DemoInventoryService() {
        super(null, null, null, null);
    }

    @Override
    public Page<InventoryDtos.AmenityResponse> search(String query, Boolean lowStock, Boolean active, Pageable pageable) {
        List<InventoryDtos.AmenityResponse> filtered = DemoDataStore.AMENITIES.stream()
                .filter(a -> active == null || a.active() == active)
                .filter(a -> !Boolean.TRUE.equals(lowStock) || a.lowStock())
                .filter(a -> query == null || query.isBlank()
                        || a.amenityName().toLowerCase().contains(query.toLowerCase()))
                .toList();
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), filtered.size());
        List<InventoryDtos.AmenityResponse> page = start >= filtered.size() ? List.of() : filtered.subList(start, end);
        return new PageImpl<>(page, pageable, filtered.size());
    }

    @Override
    public InventoryDtos.AmenityResponse get(Long id) {
        return DemoDataStore.AMENITIES.stream().filter(a -> a.id().equals(id)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Amenity not found: " + id));
    }

    @Override
    public List<InventoryDtos.AmenityResponse> lowStock() {
        return DemoDataStore.AMENITIES.stream().filter(InventoryDtos.AmenityResponse::lowStock).toList();
    }

    @Override
    public BigDecimal totalStockValue() {
        return DemoDataStore.AMENITIES.stream()
                .map(InventoryDtos.AmenityResponse::stockValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public InventoryDtos.AmenityResponse create(InventoryDtos.AmenityRequest request) {
        throw new com.staysphere.exception.BusinessException("Amenity creation is not available in demo mode");
    }

    @Override
    public InventoryDtos.AmenityResponse update(Long id, InventoryDtos.AmenityRequest request) {
        throw new com.staysphere.exception.BusinessException("Amenity update is not available in demo mode");
    }

    @Override
    public InventoryDtos.AmenityResponse stockIn(InventoryDtos.StockMovementRequest request) {
        throw new com.staysphere.exception.BusinessException("Stock-in is not available in demo mode");
    }

    @Override
    public InventoryDtos.AmenityResponse stockOut(InventoryDtos.StockMovementRequest request) {
        throw new com.staysphere.exception.BusinessException("Stock-out is not available in demo mode");
    }

    @Override
    public Page<InventoryDtos.InventoryTxnResponse> transactions(Long amenityId, Pageable pageable) {
        List<InventoryDtos.InventoryTxnResponse> filtered = DemoDataStore.recentTransactions().stream()
                .filter(t -> amenityId == null || t.amenityId().equals(amenityId))
                .toList();
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), filtered.size());
        List<InventoryDtos.InventoryTxnResponse> page = start >= filtered.size() ? List.of() : filtered.subList(start, end);
        return new PageImpl<>(page, pageable, filtered.size());
    }
}
