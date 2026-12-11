package cvb.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import cvb.backend.repository.UserRepository;
import static org.assertj.core.api.Assertions.assertThat;
import cvb.backend.dto.InventoryDtos.TicketPartRequest;
import cvb.backend.model.Part;
import cvb.backend.model.RepairStage;
import cvb.backend.model.RepairTicket;
import cvb.backend.model.User;
import cvb.backend.repository.PartRepository;
import cvb.backend.repository.RepairTicketRepository;
import cvb.backend.repository.TicketPartRepository;
import cvb.backend.repository.InvoiceRepository;
import cvb.backend.service.InvoiceService;
import cvb.backend.service.TechnicianPartsService;
import cvb.backend.security.TokenService;
import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest
@AutoConfigureMockMvc
class BackendApplicationTests {

	@Autowired
	private MockMvc mockMvc;
	@Autowired
	private UserRepository users;
	@Autowired
	private PasswordEncoder passwordEncoder;
	@Autowired
	private PartRepository parts;
	@Autowired
	private RepairTicketRepository tickets;
	@Autowired
	private TicketPartRepository ticketParts;
	@Autowired
	private TechnicianPartsService technicianParts;
	@Autowired
	private InvoiceRepository invoices;
	@Autowired
	private InvoiceService invoiceService;
	@Autowired
	private TokenService tokenService;

	@Test
	void contextLoads() {
	}

	@Test
	void protectedOwnerEndpointRejectsMissingAndInvalidTokensWith401() throws Exception {
		mockMvc.perform(get("/api/owner/staff")).andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.message").value("Authentication required. Please sign in again."));
		mockMvc.perform(get("/api/owner/staff").header("Authorization", "Bearer invalid-token"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.message").value("Authentication required. Please sign in again."));
	}

	@Test
	void inventoryStaffCanSignInAndLoadPartsAndLowStockEndpoints() throws Exception {
		String suffix = UUID.randomUUID().toString().replace("-", "");
		String password = "inventory-test-password";
		User user = new User(); user.setFullName("Inventory sign-in test"); user.setPhoneNumber("09170000003");
		user.setEmail("inventory-signin-" + suffix + "@pcfix.local"); user.setPasswordHash(passwordEncoder.encode(password));
		user.setRole("INVENTORY_STAFF"); users.saveAndFlush(user);

		var signIn = mockMvc.perform(post("/api/auth/signin").contentType(MediaType.APPLICATION_JSON)
			.content("{\"email\":\"" + user.getEmail() + "\",\"password\":\"" + password + "\"}"))
			.andExpect(status().isOk()).andReturn();
		String token = com.jayway.jsonpath.JsonPath.read(signIn.getResponse().getContentAsString(), "$.token");

		mockMvc.perform(get("/api/inventory").header("Authorization", "Bearer " + token))
			.andExpect(status().isOk());
		mockMvc.perform(get("/api/inventory/low-stock").header("Authorization", "Bearer " + token))
			.andExpect(status().isOk());
	}

	@Test
	void inventoryScreenRequestsWorkForInventoryStaffAndShopOwner() throws Exception {
		for (String role : new String[] { "INVENTORY_STAFF", "SHOP_OWNER" }) {
			String suffix = UUID.randomUUID().toString().replace("-", "");
			User user = new User(); user.setFullName("Inventory test " + role); user.setPhoneNumber("09170000003");
			user.setEmail("inventory-" + suffix + "@pcfix.local"); user.setPasswordHash("test-hash"); user.setRole(role);
			user = users.saveAndFlush(user);
			String token = "Bearer " + tokenService.createToken(user.getId());
			String sku = "I" + suffix;
			String partBody = "{\"name\":\"Integration part\",\"sku\":\"" + sku + "\",\"category\":\"Test\",\"quantityInStock\":0,\"minStockThreshold\":1,\"unitPrice\":\"10.00\"}";

			mockMvc.perform(get("/api/inventory").header("Authorization", token)).andExpect(status().isOk());
			mockMvc.perform(get("/api/inventory/low-stock").header("Authorization", token)).andExpect(status().isOk());
			mockMvc.perform(get("/api/inventory").param("search", sku).param("lowStockOnly", "true").header("Authorization", token)).andExpect(status().isOk());
			mockMvc.perform(post("/api/inventory").header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content(partBody)).andExpect(status().isCreated());
			Long partId = parts.findBySkuIgnoreCase(sku).orElseThrow().getId();
			mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/inventory/" + partId)
				.header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content(partBody)).andExpect(status().isOk());
			mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/inventory/" + partId + "/stock")
				.header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content("{\"quantityChange\":2,\"reason\":\"restock\"}")).andExpect(status().isOk());
			mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/inventory/" + partId + "/deactivate").header("Authorization", token)).andExpect(status().isOk());
			mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/inventory/" + partId + "/reactivate").header("Authorization", token)).andExpect(status().isOk());
		}
	}

	@Test
	void authenticatedRolesCanLoadTheirScreensAndWrongRolesReceive403() throws Exception {
		java.util.Map<String, String[]> screenReads = java.util.Map.of(
			"CUSTOMER", new String[] { "/api/tickets", "/api/invoices" },
			"SHOP_MANAGER", new String[] { "/api/manager/tickets", "/api/manager/technicians" },
			"TECHNICIAN", new String[] { "/api/technician/tickets", "/api/technician/parts" },
			"INVENTORY_STAFF", new String[] { "/api/inventory", "/api/inventory/low-stock" },
			"CASHIER", new String[] { "/api/cashier/tickets", "/api/cashier/invoices" },
			"SHOP_OWNER", new String[] { "/api/owner/staff", "/api/owner/reports", "/api/inventory", "/api/cashier/tickets" }
		);
		for (var entry : screenReads.entrySet()) {
			String suffix = UUID.randomUUID().toString().replace("-", "");
			User user = new User(); user.setFullName("Screen test " + entry.getKey()); user.setPhoneNumber("09170000004");
			user.setEmail("screen-" + suffix + "@pcfix.local"); user.setPasswordHash("test-hash"); user.setRole(entry.getKey());
			user = users.saveAndFlush(user);
			String token = "Bearer " + tokenService.createToken(user.getId());
			for (String path : entry.getValue()) mockMvc.perform(get(path).header("Authorization", token)).andExpect(status().isOk());
			if ("CUSTOMER".equals(entry.getKey())) {
				mockMvc.perform(get("/api/owner/staff").header("Authorization", token)).andExpect(status().isForbidden())
					.andExpect(jsonPath("$.message").value("You do not have permission to perform this action."));
			}
		}
	}

	@Test
	void badCredentialsAndMalformedBodiesReturnJsonMessages() throws Exception {
		mockMvc.perform(post("/api/auth/signin").contentType(MediaType.APPLICATION_JSON)
			.content("{\"email\":\"missing-user@pcfix.local\",\"password\":\"incorrect\"}"))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.message").value("Invalid email or password."));
		mockMvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content("{"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.message").value("Request body is malformed or contains an unsupported value."));
	}

	@Test
	@Transactional
	void publicRegistrationIgnoresRequestedStaffRoleAndNeverReturnsPasswordHash() throws Exception {
		String email = "public-role-test@pcfix.local";
		String password = "test-customer-password";
		mockMvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON)
			.content("{\"fullName\":\"Role Test\",\"phoneNumber\":\"09170000000\",\"email\":\"" + email + "\",\"password\":\"" + password + "\",\"role\":\"SHOP_OWNER\"}"))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.user.role").value("CUSTOMER"))
			.andExpect(jsonPath("$.user.passwordHash").doesNotExist())
			.andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString(password))));
		var saved = users.findByEmailIgnoreCase(email).orElseThrow();
		assertThat(saved.getRole()).isEqualTo("CUSTOMER");
		assertThat(saved.getPasswordHash()).isNotEqualTo(password);
		assertThat(passwordEncoder.matches(password, saved.getPasswordHash())).isTrue();
	}

	@Test
	void concurrentTechnicianAddsCannotOversellTheSameLastPart() throws Exception {
		String suffix = UUID.randomUUID().toString().replace("-", "");
		User tech = new User(); tech.setFullName("Concurrency Technician"); tech.setPhoneNumber("09170000001");
		tech.setEmail("concurrency-" + suffix + "@pcfix.local"); tech.setPasswordHash("test-hash"); tech.setRole("TECHNICIAN");
		tech = users.saveAndFlush(tech);
		Part part = new Part(); part.setName("Concurrency part " + suffix); part.setSku("C" + suffix);
		part.setQuantityInStock(1); part.setMinStockThreshold(1); part.setUnitPrice(new BigDecimal("10.00"));
		part = parts.saveAndFlush(part);
		RepairTicket ticket = new RepairTicket(); ticket.setTicketCode("TKT-C" + suffix.substring(0, 20));
		ticket.setDeviceName("Test device"); ticket.setStage(RepairStage.RECEIVED); ticket.setAssignedTechnician(tech);
		tickets.saveAndFlush(ticket);
		Long techId = tech.getId(); Long partId = part.getId(); String ticketCode = ticket.getTicketCode();
		CountDownLatch ready = new CountDownLatch(2); CountDownLatch start = new CountDownLatch(1);
		AtomicInteger successfulAdds = new AtomicInteger();
		var executor = Executors.newFixedThreadPool(2);
		try {
			var task = (java.util.concurrent.Callable<Void>) () -> {
				User loggedInTech = users.findById(techId).orElseThrow();
				ready.countDown(); start.await();
				try { technicianParts.add(loggedInTech, ticketCode, new TicketPartRequest(partId, 1)); successfulAdds.incrementAndGet(); }
				catch (ResponseStatusException expectedWhenStockWasClaimed) { }
				return null;
			};
			var first = executor.submit(task); var second = executor.submit(task);
			assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue(); start.countDown();
			first.get(10, TimeUnit.SECONDS); second.get(10, TimeUnit.SECONDS);
		} finally { executor.shutdownNow(); }
		assertThat(successfulAdds.get()).isEqualTo(1);
		assertThat(parts.findById(partId).orElseThrow().getQuantityInStock()).isZero();
		assertThat(ticketParts.findByTicketTicketCodeOrderByAddedAtAsc(ticketCode)).hasSize(1);
	}

	@Test
	void concurrentCashierRequestsCreateOnlyOneInvoiceForATicket() throws Exception {
		String suffix = UUID.randomUUID().toString().replace("-", "");
		User cashier = new User(); cashier.setFullName("Concurrency Cashier"); cashier.setPhoneNumber("09170000002");
		cashier.setEmail("cashier-" + suffix + "@pcfix.local"); cashier.setPasswordHash("test-hash"); cashier.setRole("CASHIER");
		cashier = users.saveAndFlush(cashier);
		RepairTicket ticket = new RepairTicket(); ticket.setTicketCode("TKT-I" + suffix.substring(0, 20));
		ticket.setDeviceName("Invoice concurrency test"); ticket.setStage(RepairStage.COMPLETED);
		ticket.setLaborFee(new BigDecimal("100.00"));
		ticket = tickets.saveAndFlush(ticket);
		Long cashierId = cashier.getId(); Long ticketId = ticket.getId(); String ticketCode = ticket.getTicketCode();
		CountDownLatch ready = new CountDownLatch(2); CountDownLatch start = new CountDownLatch(1);
		AtomicInteger created = new AtomicInteger();
		var executor = Executors.newFixedThreadPool(2);
		try {
			var task = (java.util.concurrent.Callable<Void>) () -> {
				User loggedInCashier = users.findById(cashierId).orElseThrow();
				ready.countDown(); start.await();
				try { invoiceService.createInvoice(loggedInCashier, ticketCode); created.incrementAndGet(); }
				catch (ResponseStatusException expectedWhenTicketWasAlreadyBilled) { }
				return null;
			};
			var first = executor.submit(task); var second = executor.submit(task);
			assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue(); start.countDown();
			first.get(10, TimeUnit.SECONDS); second.get(10, TimeUnit.SECONDS);
		} finally { executor.shutdownNow(); }
		assertThat(created.get()).isEqualTo(1);
		assertThat(invoices.existsByTicketId(ticketId)).isTrue();
	}

}
