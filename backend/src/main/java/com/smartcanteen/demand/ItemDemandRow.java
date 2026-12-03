package com.smartcanteen.demand;

import java.math.BigDecimal;

public record ItemDemandRow(
		Long menuItemId,
		String name,
		Long quantity,
		BigDecimal totalValue) {
}
