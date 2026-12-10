package cvb.backend.dto;

import cvb.backend.model.RepairStage;
import cvb.backend.model.RepairTicket;
import cvb.backend.model.User;
import java.time.Instant;
import java.math.BigDecimal;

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

    public record TicketDetailResponse(
        String ticketCode,
        String deviceType,
        String brandModel,
        String issueDescription,
        String contactNumber,
        RepairStage stage,
        Instant createdAt
    ) {
        public static TicketDetailResponse from(RepairTicket ticket) {
            return new TicketDetailResponse(
                ticket.getTicketCode(),
                ticket.getDeviceType(),
                ticket.getBrandModel(),
                ticket.getIssueDescription(),
                ticket.getContactNumber(),
                ticket.getStage(),
                ticket.getCreatedAt()
            );
        }
    }

    public record AssignTechnicianRequest(Long technicianId) {}

    public record TechnicianResponse(Long id, String name) {}

    public record ManagerTicketResponse(
        String ticketCode, String customerName, String deviceType, String brandModel,
        String issueDescription, RepairStage stage, Instant createdAt,
        Long technicianId, String technicianName, Instant assignedAt
    ) {
        public static ManagerTicketResponse from(RepairTicket ticket) {
            User technician = ticket.getAssignedTechnician();
            return new ManagerTicketResponse(ticket.getTicketCode(),
                ticket.getCustomer() != null ? ticket.getCustomer().getFullName() : null,
                ticket.getDeviceType(), ticket.getBrandModel(), ticket.getIssueDescription(),
                ticket.getStage(), ticket.getCreatedAt(), technician != null ? technician.getId() : null,
                technician != null ? technician.getFullName() : null, ticket.getAssignedAt());
        }
    }

    public record UpdateTechnicianStatusRequest(RepairStage stage) {}

    public record UpdateLaborFeeRequest(BigDecimal laborFee) {}

    public record TechnicianTicketResponse(
        String ticketCode, String customerName, String deviceType, String brandModel,
        String issueDescription, RepairStage stage, Instant createdAt,
        BigDecimal laborFee, Instant assignedAt
    ) {
        public static TechnicianTicketResponse from(RepairTicket ticket) {
            return new TechnicianTicketResponse(ticket.getTicketCode(),
                ticket.getCustomer() != null ? ticket.getCustomer().getFullName() : null,
                ticket.getDeviceType(), ticket.getBrandModel(), ticket.getIssueDescription(),
                ticket.getStage(), ticket.getCreatedAt(), ticket.getLaborFee(), ticket.getAssignedAt());
        }
    }
}
