package com.smartcanteen.mealsession;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;

class MealSessionServiceTest {

	private final MealSessionRepository mealSessionRepository = mock(MealSessionRepository.class);
	private final MealSessionService mealSessionService = new MealSessionService(mealSessionRepository);

	@Test
	void updatesSessionTimesWhenEndIsAfterStart() {
		MealSession breakfast = new MealSession(MealSessionName.BREAKFAST);
		when(mealSessionRepository.findById(1L)).thenReturn(Optional.of(breakfast));
		when(mealSessionRepository.save(breakfast)).thenReturn(breakfast);

		MealSessionResponse response = mealSessionService.updateDefaultTimes(
				1L, LocalTime.of(7, 0), LocalTime.of(9, 0));

		assertEquals(MealSessionName.BREAKFAST, response.name());
		assertEquals(LocalTime.of(7, 0), response.defaultStartTime());
		assertEquals(LocalTime.of(9, 0), response.defaultEndTime());
		verify(mealSessionRepository).save(breakfast);
	}

	@Test
	void rejectsSessionTimesWhenEndIsNotAfterStart() {
		assertThrows(InvalidMealSessionTimingException.class, () -> mealSessionService.updateDefaultTimes(
				1L, LocalTime.of(9, 0), LocalTime.of(7, 0)));
	}

	@Test
	void reportsUnknownSessionId() {
		when(mealSessionRepository.findById(99L)).thenReturn(Optional.empty());

		assertThrows(MealSessionNotFoundException.class, () -> mealSessionService.updateDefaultTimes(
				99L, LocalTime.of(7, 0), LocalTime.of(9, 0)));
	}
}
