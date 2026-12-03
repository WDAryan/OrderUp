package com.smartcanteen.auth;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/accounts")
@PreAuthorize("hasRole('CANTEEN_ADMIN')")
public class OperationalAccountController {

	private final OperationalAccountService accountService;

	public OperationalAccountController(OperationalAccountService accountService) {
		this.accountService = accountService;
	}

	@PostMapping
	public ResponseEntity<OperationalAccountResponse> create(
			@Valid @RequestBody CreateOperationalAccountRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(accountService.create(request));
	}

	@GetMapping
	public List<OperationalAccountResponse> getAll() {
		return accountService.getAll();
	}
}
