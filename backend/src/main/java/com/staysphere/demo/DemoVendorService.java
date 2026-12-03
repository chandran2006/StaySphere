package com.staysphere.demo;

import com.staysphere.dto.PurchaseDtos;
import com.staysphere.dto.VendorDtos;
import com.staysphere.enums.VendorStatus;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.service.VendorService;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@Profile("demo")
@Primary
public class DemoVendorService extends VendorService {

    public DemoVendorService() {
        super(null, null, null);
    }

    @Override
    public Page<VendorDtos.VendorResponse> search(String query, VendorStatus status, Pageable pageable) {
        List<VendorDtos.VendorResponse> filtered = DemoDataStore.VENDORS.stream()
                .filter(v -> status == null || v.status() == status)
                .filter(v -> query == null || query.isBlank()
                        || v.vendorName().toLowerCase().contains(query.toLowerCase())
                        || v.contactPerson().toLowerCase().contains(query.toLowerCase()))
                .toList();
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), filtered.size());
        List<VendorDtos.VendorResponse> page = start >= filtered.size() ? List.of() : filtered.subList(start, end);
        return new PageImpl<>(page, pageable, filtered.size());
    }

    @Override
    public List<VendorDtos.VendorResponse> activeVendors() {
        return DemoDataStore.VENDORS.stream().filter(v -> v.status() == VendorStatus.ACTIVE).toList();
    }

    @Override
    public VendorDtos.VendorResponse get(Long id) {
        return DemoDataStore.VENDORS.stream().filter(v -> v.id().equals(id)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Vendor not found: " + id));
    }

    @Override
    public VendorDtos.VendorResponse create(VendorDtos.VendorRequest request) {
        throw new com.staysphere.exception.BusinessException("Vendor creation is not available in demo mode");
    }

    @Override
    public VendorDtos.VendorResponse update(Long id, VendorDtos.VendorRequest request) {
        throw new com.staysphere.exception.BusinessException("Vendor update is not available in demo mode");
    }

    @Override
    public VendorDtos.VendorResponse setStatus(Long id, VendorStatus status) {
        throw new com.staysphere.exception.BusinessException("Vendor status change is not available in demo mode");
    }

    @Override
    public List<PurchaseDtos.PurchaseOrderResponse> purchaseHistory(Long id) {
        LocalDate today = LocalDate.now();
        return DemoDataStore.purchaseOrders(today).stream()
                .filter(po -> po.vendorId().equals(id)).toList();
    }
}
