package com.staysphere.demo;

import com.staysphere.dto.PurchaseDtos;
import com.staysphere.entity.PurchaseOrder;
import com.staysphere.enums.PurchaseOrderStatus;
import com.staysphere.exception.BusinessException;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.service.PurchaseOrderService;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * Demo-profile PurchaseOrderService: serves the shared in-memory purchase orders
 * from {@link DemoDataStore}. No database access.
 *
 * <p>The JPA-backed {@code PurchaseOrderService} carries {@code @Profile("!demo")},
 * so only this bean exists in demo mode.</p>
 */
@Service
@Profile("demo")
@Primary
public class DemoPurchaseOrderService extends PurchaseOrderService {

    public DemoPurchaseOrderService() {
        super(null, null, null, null, null, null);
    }

    @Override
    public Page<PurchaseDtos.PurchaseOrderResponse> search(PurchaseOrderStatus status, Long vendorId,
                                                           String query, Pageable pageable) {
        List<PurchaseDtos.PurchaseOrderResponse> filtered = DemoDataStore.purchaseOrders(LocalDate.now()).stream()
                .filter(po -> status == null || po.status() == status)
                .filter(po -> vendorId == null || po.vendorId().equals(vendorId))
                .filter(po -> query == null || query.isBlank()
                        || po.poNumber().toLowerCase().contains(query.toLowerCase())
                        || po.vendorName().toLowerCase().contains(query.toLowerCase()))
                .toList();
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), filtered.size());
        List<PurchaseDtos.PurchaseOrderResponse> page =
                start >= filtered.size() ? List.of() : filtered.subList(start, end);
        return new PageImpl<>(page, pageable, filtered.size());
    }

    @Override
    public PurchaseDtos.PurchaseOrderResponse get(Long id) {
        return DemoDataStore.purchaseOrders(LocalDate.now()).stream()
                .filter(po -> po.id().equals(id)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Purchase order not found: " + id));
    }

    @Override
    public PurchaseDtos.PurchaseOrderResponse create(PurchaseDtos.PurchaseOrderRequest request) {
        throw new BusinessException("Purchase order creation is not available in demo mode");
    }

    @Override
    public PurchaseDtos.PurchaseOrderResponse submit(Long id) {
        throw new BusinessException("Purchase order workflow is not available in demo mode");
    }

    @Override
    public PurchaseDtos.PurchaseOrderResponse approve(Long id) {
        throw new BusinessException("Purchase order workflow is not available in demo mode");
    }

    @Override
    public PurchaseDtos.PurchaseOrderResponse markOrdered(Long id) {
        throw new BusinessException("Purchase order workflow is not available in demo mode");
    }

    @Override
    public PurchaseDtos.PurchaseOrderResponse cancel(Long id) {
        throw new BusinessException("Purchase order workflow is not available in demo mode");
    }

    @Override
    public PurchaseDtos.PurchaseOrderResponse receive(Long id, PurchaseDtos.ReceiveRequest request) {
        throw new BusinessException("Purchase order receiving is not available in demo mode");
    }

    @Override
    public PurchaseOrder require(Long id) {
        throw new ResourceNotFoundException("Purchase order not found: " + id);
    }
}
