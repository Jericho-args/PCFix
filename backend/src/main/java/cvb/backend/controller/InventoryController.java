package cvb.backend.controller;

import cvb.backend.dto.InventoryDtos.PartRequest;
import cvb.backend.dto.InventoryDtos.PartResponse;
import cvb.backend.dto.InventoryDtos.StockAdjustmentRequest;
import cvb.backend.model.User;
import cvb.backend.service.InventoryService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {
    private final InventoryService service;
    public InventoryController(InventoryService service) { this.service = service; }

    @GetMapping
    public ResponseEntity<?> list(@AuthenticationPrincipal User user,
        @RequestParam(required = false) String search, @RequestParam(defaultValue = "false") boolean lowStockOnly) {
        if (!canInventory(user)) return ApiResponses.forbiddenOrUnauthenticated(user);
        return ResponseEntity.ok(service.list(search, lowStockOnly));
    }
    @GetMapping("/low-stock")
    public ResponseEntity<?> lowStock(@AuthenticationPrincipal User user) {
        if (!canInventory(user)) return ApiResponses.forbiddenOrUnauthenticated(user);
        return ResponseEntity.ok(service.lowStock());
    }
    @PostMapping
    public ResponseEntity<?> create(@AuthenticationPrincipal User user, @RequestBody PartRequest request) {
        if (!canInventory(user)) return ApiResponses.forbiddenOrUnauthenticated(user);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@AuthenticationPrincipal User user, @PathVariable Long id, @RequestBody PartRequest request) {
        if (!canInventory(user)) return ApiResponses.forbiddenOrUnauthenticated(user);
        return ResponseEntity.ok(service.update(id, request));
    }
    @PutMapping("/{id}/stock")
    public ResponseEntity<?> stock(@AuthenticationPrincipal User user, @PathVariable Long id, @RequestBody StockAdjustmentRequest request) {
        if (!canInventory(user)) return ApiResponses.forbiddenOrUnauthenticated(user);
        return ResponseEntity.ok(service.adjustStock(user, id, request));
    }
    @PutMapping("/{id}/deactivate")
    public ResponseEntity<?> deactivate(@AuthenticationPrincipal User user, @PathVariable Long id) {
        if (!canInventory(user)) return ApiResponses.forbiddenOrUnauthenticated(user);
        return ResponseEntity.ok(service.setActive(id, false));
    }
    @PutMapping("/{id}/reactivate")
    public ResponseEntity<?> reactivate(@AuthenticationPrincipal User user, @PathVariable Long id) {
        if (!canInventory(user)) return ApiResponses.forbiddenOrUnauthenticated(user);
        return ResponseEntity.ok(service.setActive(id, true));
    }
    private static boolean canInventory(User user) { return user != null && ("INVENTORY_STAFF".equalsIgnoreCase(user.getRole()) || "SHOP_OWNER".equalsIgnoreCase(user.getRole())); }
}
