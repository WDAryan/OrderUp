package com.smartcanteen.demand;

import java.math.BigDecimal;

public record DemandItemResponse(
		Long menuItemId,
		String name,
		Long quantity,
		BigDecimal totalValue) {

	static DemandItemResponse from(ItemDemandRow row) {
		return new DemandItemResponse(row.menuItemId(), row.name(), row.quantity(), row.totalValue());
	}
}
