package com.smartcanteen.common;

import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.smartcanteen.auth.UserAlreadyExistsException;
import com.smartcanteen.auth.PasswordTooLongException;
import com.smartcanteen.demand.DemandNotReadyException;
import com.smartcanteen.mealsession.InvalidMealSessionTimingException;
import com.smartcanteen.mealsession.MealSessionNotFoundException;
import com.smartcanteen.menu.FoodItemNotFoundException;
import com.smartcanteen.menu.MenuConflictException;
import com.smartcanteen.menu.MenuNotFoundException;
import com.smartcanteen.order.OrderConflictException;
import com.smartcanteen.order.OrderNotFoundException;
import com.smartcanteen.pickup.PickupConflictException;
import com.smartcanteen.pickup.PickupNotFoundException;

@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler(UserAlreadyExistsException.class)
	public ResponseEntity<ApiError> handleUserAlreadyExists(UserAlreadyExistsException exception) {
		return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(exception.getMessage()));
	}

	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<ApiError> handleAuthenticationFailure(AuthenticationException exception) {
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
				.body(new ApiError("Email or password is incorrect."));
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException exception) {
		return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ApiError("You are not allowed to perform this action."));
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ValidationError> handleValidationFailure(MethodArgumentNotValidException exception) {
		Map<String, String> fieldErrors = exception.getBindingResult().getFieldErrors().stream()
				.collect(Collectors.toMap(
						error -> error.getField(),
						error -> error.getDefaultMessage() == null ? "Invalid value." : error.getDefaultMessage(),
						(first, ignored) -> first));
		return ResponseEntity.badRequest()
				.body(new ValidationError("Request validation failed.", fieldErrors));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ApiError> handleUnreadableRequest(HttpMessageNotReadableException exception) {
		return ResponseEntity.badRequest().body(new ApiError("Request body is invalid."));
	}

	@ExceptionHandler(PasswordTooLongException.class)
	public ResponseEntity<ApiError> handlePasswordTooLong(PasswordTooLongException exception) {
		return ResponseEntity.badRequest().body(new ApiError(exception.getMessage()));
	}

	@ExceptionHandler(InvalidMealSessionTimingException.class)
	public ResponseEntity<ApiError> handleInvalidMealSessionTiming(InvalidMealSessionTimingException exception) {
		return ResponseEntity.badRequest().body(new ApiError(exception.getMessage()));
	}

	@ExceptionHandler(MealSessionNotFoundException.class)
	public ResponseEntity<ApiError> handleMealSessionNotFound(MealSessionNotFoundException exception) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError(exception.getMessage()));
	}

	@ExceptionHandler({FoodItemNotFoundException.class, MenuNotFoundException.class})
	public ResponseEntity<ApiError> handleMenuResourceNotFound(RuntimeException exception) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError(exception.getMessage()));
	}

	@ExceptionHandler(MenuConflictException.class)
	public ResponseEntity<ApiError> handleMenuConflict(MenuConflictException exception) {
		return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(exception.getMessage()));
	}

	@ExceptionHandler(OrderNotFoundException.class)
	public ResponseEntity<ApiError> handleOrderNotFound(OrderNotFoundException exception) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError(exception.getMessage()));
	}

	@ExceptionHandler(OrderConflictException.class)
	public ResponseEntity<ApiError> handleOrderConflict(OrderConflictException exception) {
		return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(exception.getMessage()));
	}

	@ExceptionHandler(DemandNotReadyException.class)
	public ResponseEntity<ApiError> handleDemandNotReady(DemandNotReadyException exception) {
		return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(exception.getMessage()));
	}

	@ExceptionHandler(PickupNotFoundException.class)
	public ResponseEntity<ApiError> handlePickupNotFound(PickupNotFoundException exception) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ApiError(exception.getMessage()));
	}

	@ExceptionHandler(PickupConflictException.class)
	public ResponseEntity<ApiError> handlePickupConflict(PickupConflictException exception) {
		return ResponseEntity.status(HttpStatus.CONFLICT).body(new ApiError(exception.getMessage()));
	}

	public record ValidationError(String message, Map<String, String> fields) {
	}
}
