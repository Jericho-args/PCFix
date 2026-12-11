package cvb.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import cvb.backend.dto.TicketDtos.CreateTicketRequest;
import cvb.backend.dto.TicketDtos.TicketResponse;
import cvb.backend.model.RepairStage;
import cvb.backend.model.RepairTicket;
import cvb.backend.model.User;
import cvb.backend.repository.RepairTicketRepository;
import cvb.backend.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private RepairTicketRepository ticketRepository;
    @Mock
    private UserRepository userRepository;

    private TicketService ticketService;

    @BeforeEach
    void setUp() {
        ticketService = new TicketService(ticketRepository, userRepository);
    }

    @Test
    void createTicketSavesDeviceDetailsAndContactNumber() {
        User customer = new User();
        customer.setId(5L);
        customer.setFullName("Maria Santos");
        customer.setPhoneNumber("0917 123 4567");

        when(ticketRepository.findByTicketCode(any())).thenReturn(Optional.empty());
        when(ticketRepository.save(any(RepairTicket.class))).thenAnswer(invocation -> {
            RepairTicket saved = invocation.getArgument(0);
            saved.setId(101L);
            return saved;
        });

        TicketResponse response = ticketService.createTicket(
            customer,
            new CreateTicketRequest(
                "Laptop",
                "Lenovo IdeaPad 3",
                "Won't turn on after a power outage",
                "0917 123 4567"
            )
        );

        assertThat(response.id()).isEqualTo(101L);
        assertThat(response.ticketCode()).startsWith("TKT-");
        assertThat(response.deviceType()).isEqualTo("Laptop");
        assertThat(response.brandModel()).isEqualTo("Lenovo IdeaPad 3");
        assertThat(response.deviceName()).isEqualTo("Lenovo IdeaPad 3 (laptop)");
        assertThat(response.issueDescription()).isEqualTo("Won't turn on after a power outage");
        assertThat(response.contactNumber()).isEqualTo("0917 123 4567");
        assertThat(response.stage()).isEqualTo(RepairStage.RECEIVED);
    }

    @Test
    void createTicketRejectsMissingIssueDescription() {
        User customer = new User();
        customer.setId(5L);

        assertThatThrownBy(() ->
            ticketService.createTicket(
                customer,
                new CreateTicketRequest("Laptop", "Lenovo IdeaPad 3", "  ", "0917 123 4567")
            )
        )
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex ->
                assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST)
            );
    }

    @Test
    void customerTicketLookupOnlyUsesTheOwnersId() {
        User customer = new User(); customer.setId(5L); customer.setRole("CUSTOMER");
        when(ticketRepository.findByTicketCodeAndCustomerId("TKT-5001", 5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.getTicketForUser(customer, "TKT-5001"))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        org.mockito.Mockito.verify(ticketRepository).findByTicketCodeAndCustomerId("TKT-5001", 5L);
    }

    @Test
    void assigningRequiresAnActiveTechnicianAndDoesNotChangeStatus() {
        User disabled = new User(); disabled.setId(8L); disabled.setRole("TECHNICIAN"); disabled.setActive(false);
        when(userRepository.findById(8L)).thenReturn(Optional.of(disabled));
        assertThatThrownBy(() -> ticketService.assignTechnician("TKT-5001", 8L))
            .isInstanceOf(ResponseStatusException.class)
            .satisfies(ex -> {
                assertThat(((ResponseStatusException) ex).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                assertThat(((ResponseStatusException) ex).getReason()).contains("Active technician");
            });

        User tech = new User(); tech.setId(9L); tech.setFullName("Tech"); tech.setRole("TECHNICIAN"); tech.setActive(true);
        RepairTicket ticket = new RepairTicket(); ticket.setId(30L); ticket.setTicketCode("TKT-5001"); ticket.setStage(RepairStage.RECEIVED);
        when(userRepository.findById(9L)).thenReturn(Optional.of(tech));
        when(ticketRepository.findByTicketCode("TKT-5001")).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(ticket)).thenReturn(ticket);

        var assigned = ticketService.assignTechnician("TKT-5001", 9L);
        assertThat(assigned.stage()).isEqualTo(RepairStage.RECEIVED);
        assertThat(ticket.getAssignedTechnician()).isSameAs(tech);
    }

    @Test
    void repairStatusesHaveExactlyTheSixSupportedValues() {
        assertThat(RepairStage.values()).containsExactly(RepairStage.RECEIVED, RepairStage.DIAGNOSING,
            RepairStage.WAITING_FOR_PARTS, RepairStage.REPAIRING, RepairStage.READY_FOR_PICKUP, RepairStage.COMPLETED);
    }
}
