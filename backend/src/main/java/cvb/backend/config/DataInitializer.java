package cvb.backend.config;

import cvb.backend.model.RepairStage;
import cvb.backend.model.RepairTicket;
import cvb.backend.repository.RepairTicketRepository;
import cvb.backend.service.TicketService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner seedPreviewTicket(RepairTicketRepository ticketRepository) {
        return args -> {
            RepairTicket sample = ticketRepository
                .findByTicketCode(TicketService.PREVIEW_TICKET_CODE)
                .orElseGet(RepairTicket::new);

            if (sample.getId() == null) {
                sample.setTicketCode(TicketService.PREVIEW_TICKET_CODE);
                sample.setDeviceType("Laptop");
                sample.setBrandModel("Lenovo IdeaPad 3");
                sample.setDeviceName("Lenovo IdeaPad 3 (laptop)");
                sample.setIssueDescription("Won't turn on after a power outage");
                sample.setStage(RepairStage.REPAIRING);
                ticketRepository.save(sample);
            } else if (sample.getDeviceType() == null || sample.getBrandModel() == null) {
                sample.setDeviceType("Laptop");
                sample.setBrandModel("Lenovo IdeaPad 3");
                ticketRepository.save(sample);
            }
        };
    }
}
