package cvb.backend.service;

import cvb.backend.dto.InventoryDtos.*;
import cvb.backend.model.Part;
import cvb.backend.model.StockMovement;
import cvb.backend.model.User;
import cvb.backend.repository.PartRepository;
import cvb.backend.repository.StockMovementRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class InventoryService {
    private final PartRepository parts;
    private final StockMovementRepository movements;
    public InventoryService(PartRepository parts, StockMovementRepository movements) { this.parts = parts; this.movements = movements; }

    @Transactional(readOnly = true)
    public List<PartResponse> list(String search, boolean lowOnly) {
        return parts.searchParts(search == null || search.isBlank() ? null : search.trim(), lowOnly).stream().map(PartResponse::from).toList();
    }
    @Transactional(readOnly = true)
    public List<PartResponse> lowStock() { return parts.findLowStock().stream().map(PartResponse::from).toList(); }

    @Transactional
    public PartResponse create(PartRequest request) {
        validate(request);
        String sku = clean(request.sku());
        if (!sku.isEmpty() && parts.existsBySkuIgnoreCase(sku)) throw conflict("A part with this SKU already exists.");
        Part part = new Part(); apply(part, request); part.setActive(true);
        return PartResponse.from(parts.save(part));
    }
    @Transactional
    public PartResponse update(Long id, PartRequest request) {
        validate(request);
        Part part = getPart(id);
        String sku = clean(request.sku());
        if (!sku.isEmpty() && parts.findBySkuIgnoreCase(sku).filter(existing -> !existing.getId().equals(id)).isPresent()) throw conflict("A part with this SKU already exists.");
        int currentStock = part.getQuantityInStock();
        apply(part, request);
        part.setQuantityInStock(currentStock);
        return PartResponse.from(parts.save(part));
    }
    @Transactional
    public PartResponse setActive(Long id, boolean active) { Part part = getPart(id); part.setActive(active); return PartResponse.from(parts.save(part)); }

    @Transactional
    public PartResponse adjustStock(User user, Long id, StockAdjustmentRequest request) {
        if (request == null || request.quantityChange() == null || request.quantityChange() == 0 || clean(request.reason()).isEmpty()) throw badRequest("Enter a non-zero stock adjustment and a reason.");
        if (request.reason().trim().length() > 40) throw badRequest("Adjustment reason must be 40 characters or fewer.");
        if (parts.adjustIfNonNegative(id, request.quantityChange()) == 0) {
            if (parts.findById(id).isEmpty()) throw notFound("Part not found.");
            throw badRequest("Stock cannot be reduced below zero.");
        }
        Part part = getPart(id);
        StockMovement movement = new StockMovement(); movement.setPart(part); movement.setQuantityChange(request.quantityChange());
        movement.setReason(clean(request.reason())); movement.setChangedBy(user); movements.save(movement);
        return PartResponse.from(part);
    }

    private Part getPart(Long id) { return parts.findById(id).orElseThrow(() -> notFound("Part not found.")); }
    private static void validate(PartRequest request) {
        if (request == null || clean(request.name()).isEmpty()) throw badRequest("Part name is required.");
        if (request.quantityInStock() == null || request.quantityInStock() < 0) throw badRequest("Stock cannot be negative.");
        if (request.minStockThreshold() == null || request.minStockThreshold() < 0) throw badRequest("Minimum stock cannot be negative.");
        if (request.unitPrice() == null || request.unitPrice().signum() < 0 || request.unitPrice().scale() > 2) throw badRequest("Price must be non-negative and have at most 2 decimal places.");
    }
    private static void apply(Part part, PartRequest request) {
        part.setName(clean(request.name())); part.setSku(blankToNull(request.sku())); part.setCategory(blankToNull(request.category()));
        part.setQuantityInStock(request.quantityInStock()); part.setMinStockThreshold(request.minStockThreshold());
        part.setUnitPrice(request.unitPrice().setScale(2));
    }
    private static String clean(String s) { return s == null ? "" : s.trim(); }
    private static String blankToNull(String s) { String c = clean(s); return c.isEmpty() ? null : c; }
    private static ResponseStatusException badRequest(String s) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, s); }
    private static ResponseStatusException notFound(String s) { return new ResponseStatusException(HttpStatus.NOT_FOUND, s); }
    private static ResponseStatusException conflict(String s) { return new ResponseStatusException(HttpStatus.CONFLICT, s); }
}
