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

    private TicketService ticketService;

    @BeforeEach
    void setUp() {
        ticketService = new TicketService(ticketRepository);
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
}
