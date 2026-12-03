package com.smartcanteen.demand;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.smartcanteen.mealsession.MealSessionName;

@RestController
@RequestMapping("/api/kitchen/demand")
public class DemandController {

	private final DemandService demandService;

	public DemandController(DemandService demandService) {
		this.demandService = demandService;
	}

	@GetMapping
	@PreAuthorize("hasAnyRole('KITCHEN_STAFF', 'CANTEEN_ADMIN')")
	public DemandResponse getDemand(
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
			@RequestParam MealSessionName session) {
		return demandService.getDemand(date, session);
	}
}
