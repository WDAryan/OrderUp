package com.smartcanteen.mealsession;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class MealSessionController {

	private final MealSessionService mealSessionService;

	public MealSessionController(MealSessionService mealSessionService) {
		this.mealSessionService = mealSessionService;
	}

	@GetMapping("/meal-sessions")
	public List<MealSessionResponse> getMealSessions() {
		return mealSessionService.getMealSessions();
	}

	@PutMapping("/admin/meal-sessions/{sessionId}/timing")
	@PreAuthorize("hasRole('CANTEEN_ADMIN')")
	public MealSessionResponse updateDefaultTimes(
			@PathVariable Long sessionId,
			@Valid @RequestBody UpdateMealSessionTimingRequest request) {
		return mealSessionService.updateDefaultTimes(
				sessionId, request.defaultStartTime(), request.defaultEndTime());
	}
}
