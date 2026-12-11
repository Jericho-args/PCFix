package cvb.backend.dto;

import cvb.backend.model.Part;
import cvb.backend.model.TicketPart;
import java.math.BigDecimal;
import java.time.Instant;

public final class InventoryDtos {
    private InventoryDtos() {}
    public record PartRequest(String name, String sku, String category, Integer quantityInStock, Integer minStockThreshold, BigDecimal unitPrice) {}
    public record StockAdjustmentRequest(Integer quantityChange, String reason) {}
    public record PartResponse(Long id, String name, String sku, String category, int quantityInStock, int minStockThreshold, BigDecimal unitPrice, boolean active, boolean lowStock, Instant updatedAt) {
        public static PartResponse from(Part part) {
            return new PartResponse(part.getId(), part.getName(), part.getSku(), part.getCategory(), part.getQuantityInStock(), part.getMinStockThreshold(), part.getUnitPrice(), part.isActive(), part.getQuantityInStock() <= part.getMinStockThreshold(), part.getUpdatedAt());
        }
    }
    public record TicketPartRequest(Long partId, Integer quantity) {}
    public record TicketPartResponse(Long id, Long partId, String partName, Integer quantity, BigDecimal unitPrice, BigDecimal lineTotal, Instant addedAt) {
        public static TicketPartResponse from(TicketPart use) {
            BigDecimal lineTotal = use.getUnitPriceAtUse().multiply(BigDecimal.valueOf(use.getQuantityUsed()));
            return new TicketPartResponse(use.getId(), use.getPart().getId(), use.getPart().getName(), use.getQuantityUsed(), use.getUnitPriceAtUse(), lineTotal, use.getAddedAt());
        }
    }
}
