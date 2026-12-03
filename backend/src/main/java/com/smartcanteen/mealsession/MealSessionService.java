package com.smartcanteen.mealsession;

import java.time.LocalTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MealSessionService {

	private final MealSessionRepository mealSessionRepository;

	public MealSessionService(MealSessionRepository mealSessionRepository) {
		this.mealSessionRepository = mealSessionRepository;
	}

	@Transactional(readOnly = true)
	public List<MealSessionResponse> getMealSessions() {
		return mealSessionRepository.findAllByOrderByIdAsc().stream()
				.map(MealSessionResponse::from)
				.toList();
	}

	@Transactional
	public MealSessionResponse updateDefaultTimes(Long sessionId, LocalTime startTime, LocalTime endTime) {
		if (!endTime.isAfter(startTime)) {
			throw new InvalidMealSessionTimingException();
		}

		MealSession mealSession = mealSessionRepository.findById(sessionId)
				.orElseThrow(() -> new MealSessionNotFoundException(sessionId));
		mealSession.updateDefaultTimes(startTime, endTime);
		return MealSessionResponse.from(mealSessionRepository.save(mealSession));
	}
}
