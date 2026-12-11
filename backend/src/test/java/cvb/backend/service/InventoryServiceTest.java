package cvb.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import cvb.backend.dto.InventoryDtos.PartRequest;
import cvb.backend.dto.InventoryDtos.StockAdjustmentRequest;
import cvb.backend.model.Part;
import cvb.backend.model.User;
import cvb.backend.repository.PartRepository;
import cvb.backend.repository.StockMovementRepository;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {
    @Mock PartRepository parts;
    @Mock StockMovementRepository movements;
    private InventoryService service;
    private User staff;

    @BeforeEach void setup() { service = new InventoryService(parts, movements); staff = new User(); staff.setId(2L); }

    @Test void rejectsNegativeStockAndMoneyWithExcessPrecision() {
        assertStatus(() -> service.create(new PartRequest("SSD", "SSD-1", null, -1, 2, new BigDecimal("10.00"))), HttpStatus.BAD_REQUEST);
        assertStatus(() -> service.create(new PartRequest("SSD", "SSD-1", null, 2, 2, new BigDecimal("10.001"))), HttpStatus.BAD_REQUEST);
        verify(parts, never()).save(any());
    }

    @Test void editCannotChangeStockOutsideTheAuditedAdjustmentFlow() {
        Part existing = new Part(); existing.setId(8L); existing.setName("Old"); existing.setQuantityInStock(6);
        when(parts.findById(8L)).thenReturn(Optional.of(existing));
        when(parts.save(existing)).thenReturn(existing);

        var result = service.update(8L, new PartRequest("New name", "SKU-8", null, 500, 3, new BigDecimal("5.25")));

        assertThat(result.quantityInStock()).isEqualTo(6);
        assertThat(result.name()).isEqualTo("New name");
    }

    @Test void stockAdjustmentRequiresReasonAndDoesNotAllowNegativeBalance() {
        assertStatus(() -> service.adjustStock(staff, 8L, new StockAdjustmentRequest(-1, "")), HttpStatus.BAD_REQUEST);
        when(parts.adjustIfNonNegative(8L, -3)).thenReturn(0);
        when(parts.findById(8L)).thenReturn(Optional.of(new Part()));
        assertStatus(() -> service.adjustStock(staff, 8L, new StockAdjustmentRequest(-3, "Count correction")), HttpStatus.BAD_REQUEST);
        verifyNoInteractions(movements);
    }

    @Test void lowStockListUsesRepositoryDetectionAndDeactivationKeepsThePart() {
        Part part = new Part(); part.setId(8L); part.setName("SSD"); part.setQuantityInStock(2); part.setMinStockThreshold(5);
        when(parts.findLowStock()).thenReturn(List.of(part));
        when(parts.findById(8L)).thenReturn(Optional.of(part));
        when(parts.save(part)).thenReturn(part);

        assertThat(service.lowStock()).singleElement().satisfies(low -> assertThat(low.lowStock()).isTrue());
        var result = service.setActive(8L, false);

        assertThat(result.active()).isFalse();
        verify(parts, never()).delete(any());
    }

    private static void assertStatus(org.assertj.core.api.ThrowableAssert.ThrowingCallable action, HttpStatus status) {
        assertThatThrownBy(action).isInstanceOf(ResponseStatusException.class)
            .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode()).isEqualTo(status));
    }
}
