package cvb.backend.service;

import cvb.backend.dto.TicketDtos.CreateTicketRequest;
import cvb.backend.dto.TicketDtos.TicketResponse;
import cvb.backend.model.RepairStage;
import cvb.backend.model.RepairTicket;
import cvb.backend.model.User;
import cvb.backend.repository.RepairTicketRepository;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TicketService {

    public static final String PREVIEW_TICKET_CODE = "TKT-1038";

    private final RepairTicketRepository ticketRepository;

    public TicketService(RepairTicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    @Transactional(readOnly = true)
    public TicketResponse getPreviewTicket() {
        return ticketRepository.findByTicketCode(PREVIEW_TICKET_CODE)
            .map(TicketResponse::from)
            .orElseGet(() -> new TicketResponse(
                0L,
                PREVIEW_TICKET_CODE,
                "Laptop",
                "Lenovo IdeaPad 3",
                "Lenovo IdeaPad 3 (laptop)",
                "Won't turn on after a power outage",
                null,
                RepairStage.REPAIRING,
                null,
                null
            ));
    }

    @Transactional(readOnly = true)
    public List<TicketResponse> getTicketsForUser(User user) {
        return ticketRepository.findByCustomerIdOrderByCreatedAtDesc(user.getId())
            .stream()
            .map(TicketResponse::from)
            .toList();
    }

    @Transactional
    public TicketResponse createTicket(User user, CreateTicketRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required.");
        }

        String deviceType = trimToEmpty(request.deviceType());
        String brandModel = trimToEmpty(request.brandModel());
        String issueDescription = trimToEmpty(request.issueDescription());
        String contactNumber = trimToEmpty(request.contactNumber());

        if (deviceType.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Device type is required.");
        }
        if (brandModel.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Brand and model is required.");
        }
        if (issueDescription.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please describe what's wrong with the device.");
        }
        if (contactNumber.isEmpty()) {
            contactNumber = user.getPhoneNumber();
        }

        String formattedDeviceName = brandModel + " (" + deviceType.toLowerCase(Locale.ROOT) + ")";

        RepairTicket ticket = new RepairTicket();
        ticket.setTicketCode(generateTicketCode());
        ticket.setDeviceType(deviceType);
        ticket.setBrandModel(brandModel);
        ticket.setDeviceName(formattedDeviceName);
        ticket.setIssueDescription(issueDescription);
        ticket.setContactNumber(contactNumber);
        ticket.setStage(RepairStage.RECEIVED);
        ticket.setCustomer(user);

        return TicketResponse.from(ticketRepository.save(ticket));
    }

    private static String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    private String generateTicketCode() {
        for (int i = 0; i < 10; i++) {
            int number = ThreadLocalRandom.current().nextInt(1041, 9999);
            String code = "TKT-" + number;
            if (ticketRepository.findByTicketCode(code).isEmpty()) {
                return code;
            }
        }
        return "TKT-" + (System.currentTimeMillis() % 100000);
    }
}
