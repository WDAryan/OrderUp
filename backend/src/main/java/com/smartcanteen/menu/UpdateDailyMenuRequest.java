package com.smartcanteen.menu;

import java.time.LocalTime;

import jakarta.validation.constraints.NotNull;

public record UpdateDailyMenuRequest(@NotNull LocalTime serviceStartTime) {
}
