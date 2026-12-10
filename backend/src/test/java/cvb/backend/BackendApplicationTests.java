package cvb.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@AutoConfigureMockMvc
class BackendApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void contextLoads() {
	}

	@Test
	void protectedOwnerEndpointRejectsMissingAndInvalidTokensWith401() throws Exception {
		mockMvc.perform(get("/api/owner/staff")).andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/owner/staff").header("Authorization", "Bearer invalid-token"))
			.andExpect(status().isUnauthorized());
	}

}
