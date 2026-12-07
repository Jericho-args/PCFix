package cvb.backend.dto;

import cvb.backend.model.RepairStage;
import cvb.backend.model.RepairTicket;
import java.time.Instant;

public final class TicketDtos {

    private TicketDtos() {}

    public record CreateTicketRequest(
        String deviceType,
        String brandModel,
        String issueDescription,
        String contactNumber
    ) {}

    public record UpdateStageRequest(
        RepairStage stage
    ) {}

    public record TicketResponse(
        Long id,
        String ticketCode,
        String deviceType,
        String brandModel,
        String deviceName,
        String issueDescription,
        String contactNumber,
        RepairStage stage,
        String customerName,
        Instant createdAt
    ) {
        public static TicketResponse from(RepairTicket ticket) {
            return new TicketResponse(
                ticket.getId(),
                ticket.getTicketCode(),
                ticket.getDeviceType(),
                ticket.getBrandModel(),
                ticket.getDeviceName(),
                ticket.getIssueDescription(),
                ticket.getContactNumber(),
                ticket.getStage(),
                ticket.getCustomer() != null ? ticket.getCustomer().getFullName() : null,
                ticket.getCreatedAt()
            );
        }
    }
}
