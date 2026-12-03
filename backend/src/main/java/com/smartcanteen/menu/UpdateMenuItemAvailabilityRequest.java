package com.smartcanteen.menu;

import jakarta.validation.constraints.NotNull;

public record UpdateMenuItemAvailabilityRequest(@NotNull Boolean available) {
}
