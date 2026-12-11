package cvb.backend.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import cvb.backend.model.User;
import cvb.backend.service.InvoiceService;
import cvb.backend.service.InventoryService;
import cvb.backend.service.OwnerReportsService;
import cvb.backend.service.OwnerStaffService;
import cvb.backend.service.TicketService;
import cvb.backend.service.TechnicianPartsService;
import cvb.backend.controller.CashierController;
import cvb.backend.controller.CustomerInvoiceController;
import cvb.backend.controller.ManagerController;
import cvb.backend.controller.OwnerStaffController;
import cvb.backend.controller.TechnicianController;
import cvb.backend.controller.TicketController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class RoleBoundaryControllerTest {
    @Mock InventoryService inventoryService;
    @Mock TechnicianPartsService technicianPartsService;
    @Mock OwnerReportsService reportsService;
    @Mock OwnerStaffService ownerStaffService;
    @Mock TicketService ticketService;
    @Mock InvoiceService invoiceService;
    private InventoryController inventory;
    private TechnicianPartsController technician;
    private OwnerReportsController reports;
    private OwnerStaffController ownerStaff;
    private TicketController customerTickets;
    private CustomerInvoiceController customerInvoices;
    private ManagerController manager;
    private TechnicianController technicianTickets;
    private CashierController cashier;

    @BeforeEach void setup() {
        inventory = new InventoryController(inventoryService);
        technician = new TechnicianPartsController(technicianPartsService);
        reports = new OwnerReportsController(reportsService);
        ownerStaff = new OwnerStaffController(ownerStaffService);
        customerTickets = new TicketController(ticketService);
        customerInvoices = new CustomerInvoiceController(invoiceService);
        manager = new ManagerController(ticketService);
        technicianTickets = new TechnicianController(ticketService);
        cashier = new CashierController(invoiceService);
    }

    @Test void inventoryRequiresInventoryStaffOrOwner() {
        assertThat(inventory.list(user("CUSTOMER"), null, false).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(inventory.lowStock(user("TECHNICIAN")).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(inventory.list(null, null, false).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(inventoryService);
    }

    @Test void technicianPartsRequiresTechnicianRole() {
        assertThat(technician.parts(user("CUSTOMER")).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(technician.parts(null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(technicianPartsService);
    }

    @Test void ownerReportsRequiresOwnerRole() {
        assertThat(reports.report(user("SHOP_MANAGER"), null, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(reports.report(null, null, null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verifyNoInteractions(reportsService);
    }

    @Test void everyEndpointGroupEnforcesItsRoleMatrix() {
        String[] roles = { "CUSTOMER", "SHOP_MANAGER", "TECHNICIAN", "INVENTORY_STAFF", "CASHIER", "SHOP_OWNER" };
        for (String role : roles) {
            assertRole(customerTickets.myTickets(user(role)), role.equals("CUSTOMER"));
            assertRole(customerInvoices.invoices(user(role)), role.equals("CUSTOMER"));
            assertRole(manager.tickets(user(role), false), role.equals("SHOP_MANAGER") || role.equals("SHOP_OWNER"));
            assertRole(technicianTickets.assignedTickets(user(role)), role.equals("TECHNICIAN"));
            assertRole(inventory.list(user(role), null, false), role.equals("INVENTORY_STAFF") || role.equals("SHOP_OWNER"));
            assertRole(cashier.tickets(user(role)), role.equals("CASHIER") || role.equals("SHOP_OWNER"));
            assertRole(ownerStaff.list(user(role)), role.equals("SHOP_OWNER"));
            assertRole(reports.report(user(role), null, null), role.equals("SHOP_OWNER"));
            assertRole(technician.parts(user(role)), role.equals("TECHNICIAN"));
        }
    }

    private static void assertRole(org.springframework.http.ResponseEntity<?> response, boolean allowed) {
        assertThat(response.getStatusCode()).isEqualTo(allowed ? HttpStatus.OK : HttpStatus.FORBIDDEN);
        if (!allowed) {
            assertThat(response.getBody()).isInstanceOf(cvb.backend.dto.AuthDtos.ApiError.class);
            assertThat(response.getBody().toString()).contains("message");
        }
    }

    private static User user(String role) { User user = new User(); user.setId(1L); user.setRole(role); return user; }
}
