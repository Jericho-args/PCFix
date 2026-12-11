package cvb.backend.service;

import cvb.backend.dto.TicketDtos.CreateTicketRequest;
import cvb.backend.dto.TicketDtos.TicketResponse;
import cvb.backend.dto.TicketDtos.TicketDetailResponse;
import cvb.backend.dto.TicketDtos.ManagerTicketResponse;
import cvb.backend.dto.TicketDtos.TechnicianResponse;
import cvb.backend.dto.TicketDtos.TechnicianTicketResponse;
import cvb.backend.dto.TicketDtos.UpdateLaborFeeRequest;
import cvb.backend.dto.TicketDtos.UpdateTechnicianStatusRequest;
import cvb.backend.model.User;
import cvb.backend.repository.UserRepository;
import cvb.backend.model.RepairStage;
import cvb.backend.model.RepairTicket;
import cvb.backend.model.User;
import cvb.backend.repository.RepairTicketRepository;
import java.util.List;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TicketService {

    public static final String PREVIEW_TICKET_CODE = "TKT-1038";

    private final RepairTicketRepository ticketRepository;
    private final UserRepository userRepository;

    @Autowired
    public TicketService(RepairTicketRepository ticketRepository, UserRepository userRepository) {
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
    }

    public TicketService(RepairTicketRepository ticketRepository) {
        this(ticketRepository, null);
    }

    @Transactional(readOnly = true)
    public List<ManagerTicketResponse> getManagerTickets(boolean unassignedOnly) {
        List<RepairTicket> tickets = unassignedOnly
            ? ticketRepository.findByAssignedTechnicianIsNullOrderByCreatedAtDesc()
            : ticketRepository.findAllByOrderByCreatedAtDesc();
        return tickets.stream().map(ManagerTicketResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<TechnicianResponse> getTechnicians() {
        return userRepository.findByRoleIgnoreCaseAndActiveTrueOrderByFullNameAsc("TECHNICIAN").stream()
            .map(user -> new TechnicianResponse(user.getId(), user.getFullName())).toList();
    }

    @Transactional
    public ManagerTicketResponse assignTechnician(String ticketCode, Long technicianId) {
        User technician = userRepository.findById(technicianId)
            .filter(user -> user.isActive() && "TECHNICIAN".equalsIgnoreCase(user.getRole()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Active technician account not found."));
        RepairTicket ticket = ticketRepository.findByTicketCode(ticketCode)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Repair ticket not found."));
        ticket.setAssignedTechnician(technician);
        ticket.setAssignedAt(java.time.Instant.now());
        return ManagerTicketResponse.from(ticketRepository.save(ticket));
    }

    @Transactional(readOnly = true)
    public List<TechnicianTicketResponse> getTicketsForTechnician(User technician) {
        return ticketRepository.findByAssignedTechnicianIdOrderByCreatedAtDesc(technician.getId())
            .stream().map(TechnicianTicketResponse::from).toList();
    }

    @Transactional
    public TechnicianTicketResponse updateTechnicianStatus(
        User technician, String ticketCode, UpdateTechnicianStatusRequest request
    ) {
        if (request == null || request.stage() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid ticket status is required.");
        }
        RepairTicket ticket = findAssignedTicket(technician, ticketCode);
        ticket.setStage(request.stage());
        ticket.setStatusUpdatedAt(java.time.Instant.now());
        return TechnicianTicketResponse.from(ticketRepository.save(ticket));
    }

    @Transactional
    public TechnicianTicketResponse updateTechnicianLaborFee(
        User technician, String ticketCode, UpdateLaborFeeRequest request
    ) {
        BigDecimal laborFee = request == null ? null : request.laborFee();
        if (laborFee == null || laborFee.signum() < 0 || laborFee.scale() > 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Labor fee must be non-negative and have no more than 2 decimal places.");
        }
        RepairTicket ticket = findAssignedTicket(technician, ticketCode);
        ticket.setLaborFee(laborFee);
        return TechnicianTicketResponse.from(ticketRepository.save(ticket));
    }

    private RepairTicket findAssignedTicket(User technician, String ticketCode) {
        return ticketRepository.findByTicketCodeAndAssignedTechnicianId(ticketCode, technician.getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Assigned repair ticket not found."));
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

    @Transactional(readOnly = true)
    public TicketDetailResponse getTicketForUser(User user, String ticketCode) {
        return ticketRepository.findByTicketCodeAndCustomerId(ticketCode, user.getId())
            .map(TicketDetailResponse::from)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Repair ticket not found."));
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
