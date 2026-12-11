package cvb.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import cvb.backend.dto.InventoryDtos.TicketPartRequest;
import cvb.backend.model.Part;
import cvb.backend.model.RepairTicket;
import cvb.backend.model.TicketPart;
import cvb.backend.model.User;
import cvb.backend.repository.PartRepository;
import cvb.backend.repository.InvoiceRepository;
import cvb.backend.repository.RepairTicketRepository;
import cvb.backend.repository.TicketPartRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class TechnicianPartsServiceTest {
    @Mock PartRepository parts;
    @Mock TicketPartRepository uses;
    @Mock RepairTicketRepository tickets;
    @Mock InvoiceRepository invoices;
    private TechnicianPartsService service;
    private User technician;
    private RepairTicket ticket;
    private Part part;

    @BeforeEach void setup() {
        service = new TechnicianPartsService(parts, uses, tickets, invoices);
        technician = new User(); technician.setId(4L); technician.setRole("TECHNICIAN");
        ticket = new RepairTicket(); ticket.setId(11L); ticket.setTicketCode("TKT-11");
        part = new Part(); part.setId(9L); part.setName("SSD"); part.setUnitPrice(new BigDecimal("850.00")); part.setActive(true);
        lenient().when(tickets.findByTicketCodeAndAssignedTechnicianId("TKT-11", 4L)).thenReturn(Optional.of(ticket));
        lenient().when(tickets.findByTicketCodeAndAssignedTechnicianIdForUpdate("TKT-11", 4L)).thenReturn(Optional.of(ticket));
    }

    @Test void addsPartOnlyAfterAtomicStockDeductionAndSnapshotsPrice() {
        when(parts.findById(9L)).thenReturn(Optional.of(part));
        when(parts.deductIfAvailable(9L, 2)).thenReturn(1);
        when(uses.save(any(TicketPart.class))).thenAnswer(call -> call.getArgument(0));

        var result = service.add(technician, "TKT-11", new TicketPartRequest(9L, 2));

        assertThat(result.partName()).isEqualTo("SSD");
        assertThat(result.quantity()).isEqualTo(2);
        assertThat(result.unitPrice()).isEqualByComparingTo("850.00");
        assertThat(result.lineTotal()).isEqualByComparingTo("1700.00");
        verify(parts).deductIfAvailable(9L, 2);
        verify(uses).save(any(TicketPart.class));
    }

    @Test void rejectsInsufficientStockWithoutSavingPartUse() {
        when(parts.findById(9L)).thenReturn(Optional.of(part));
        when(parts.deductIfAvailable(9L, 3)).thenReturn(0);

        assertBadRequest(() -> service.add(technician, "TKT-11", new TicketPartRequest(9L, 3)));
        verify(uses, never()).save(any());
    }

    @Test void removingPartReturnsItsQuantityToStockAndIsScopedToTicket() {
        TicketPart use = new TicketPart(); use.setId(12L); use.setPart(part); use.setQuantityUsed(2);
        when(uses.findByIdAndTicketTicketCodeForUpdate(12L, "TKT-11")).thenReturn(Optional.of(use));

        service.remove(technician, "TKT-11", 12L);

        verify(parts).returnStock(9L, 2);
        verify(uses).delete(use);
        verify(uses).findByIdAndTicketTicketCodeForUpdate(12L, "TKT-11");
    }

    @Test void cannotAddPartsToAnotherTechniciansTicket() {
        when(tickets.findByTicketCodeAndAssignedTechnicianId("TKT-OTHER", 4L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.ticketParts(technician, "TKT-OTHER"))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        verifyNoInteractions(uses);
    }

    @Test void billedTicketPartsCannotBeChanged() {
        when(invoices.existsByTicketId(11L)).thenReturn(true);
        assertThatThrownBy(() -> service.add(technician, "TKT-11", new TicketPartRequest(9L, 1)))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
        verifyNoInteractions(parts);
        verifyNoInteractions(uses);
    }

    private static void assertBadRequest(org.assertj.core.api.ThrowableAssert.ThrowingCallable action) {
        assertThatThrownBy(action).isInstanceOf(ResponseStatusException.class)
            .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }
}
