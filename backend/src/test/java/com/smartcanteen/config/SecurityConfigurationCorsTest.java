package com.smartcanteen.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.filter.CorsFilter;

class SecurityConfigurationCorsTest {

	@Test
	void allowsRegistrationPreflightFromBothLocalFrontendOrigins() throws Exception {
		var source = new SecurityConfiguration().corsConfigurationSource("http://localhost:5173");
		for (String origin : List.of("http://localhost:5173", "http://127.0.0.1:5173")) {
			var filter = new CorsFilter(source);
			var request = new MockHttpServletRequest();
			request.setMethod("OPTIONS");
			request.setRequestURI("/api/auth/register");
			request.addHeader("Origin", origin);
			request.addHeader("Access-Control-Request-Method", "POST");
			request.addHeader("Access-Control-Request-Headers", "content-type");
			var response = new MockHttpServletResponse();

			filter.doFilter(request, response, new MockFilterChain());

			assertEquals(origin, response.getHeader("Access-Control-Allow-Origin"));
			assertEquals(200, response.getStatus());
		}
	}

	@Test
	void keepsCustomDeploymentOriginRestricted() throws Exception {
		var source = new SecurityConfiguration().corsConfigurationSource("https://canteen.example");
		var filter = new CorsFilter(source);
		var request = new MockHttpServletRequest();
		request.setMethod("OPTIONS");
		request.setRequestURI("/api/auth/register");
		request.addHeader("Origin", "http://127.0.0.1:5173");
		request.addHeader("Access-Control-Request-Method", "POST");
		request.addHeader("Access-Control-Request-Headers", "content-type");
		var response = new MockHttpServletResponse();

		filter.doFilter(request, response, new MockFilterChain());

		assertEquals(403, response.getStatus());
	}
}
