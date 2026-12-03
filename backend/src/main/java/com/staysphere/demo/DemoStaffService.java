package com.staysphere.demo;

import com.staysphere.dto.StaffDtos;
import com.staysphere.exception.ResourceNotFoundException;
import com.staysphere.service.StaffService;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Profile("demo")
@Primary
public class DemoStaffService extends StaffService {

    public DemoStaffService() {
        super(null, null, null);
    }

    @Override
    public Page<StaffDtos.StaffResponse> search(String query, String department, Boolean active, Pageable pageable) {
        List<StaffDtos.StaffResponse> filtered = DemoDataStore.STAFF.stream()
                .filter(s -> active == null || s.active() == active)
                .filter(s -> department == null || department.isBlank()
                        || s.department().equalsIgnoreCase(department))
                .filter(s -> query == null || query.isBlank()
                        || s.fullName().toLowerCase().contains(query.toLowerCase())
                        || s.staffCode().toLowerCase().contains(query.toLowerCase()))
                .toList();
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), filtered.size());
        List<StaffDtos.StaffResponse> page = start >= filtered.size() ? List.of() : filtered.subList(start, end);
        return new PageImpl<>(page, pageable, filtered.size());
    }

    @Override
    public List<StaffDtos.StaffResponse> active() {
        return DemoDataStore.STAFF.stream().filter(StaffDtos.StaffResponse::active).toList();
    }

    @Override
    public StaffDtos.StaffResponse get(Long id) {
        return DemoDataStore.STAFF.stream().filter(s -> s.id().equals(id)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found: " + id));
    }

    @Override
    public StaffDtos.StaffResponse create(StaffDtos.StaffRequest request) {
        throw new com.staysphere.exception.BusinessException("Staff creation is not available in demo mode");
    }

    @Override
    public StaffDtos.StaffResponse update(Long id, StaffDtos.StaffRequest request) {
        throw new com.staysphere.exception.BusinessException("Staff update is not available in demo mode");
    }
}
