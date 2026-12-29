package com.serveos.profit;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.serveos.sales.DailySales;

// One day of sales behind the total, with the parts needed to edit it.
public record SalesLine(Long id, LocalDate date, BigDecimal cashSales, BigDecimal cardSales,
		BigDecimal deliverySales, BigDecimal total) {

	static SalesLine from(DailySales sales) {
		return new SalesLine(sales.getId(), sales.getSaleDate(), sales.getCashSales(), sales.getCardSales(),
				sales.getDeliverySales(), sales.getTotal());
	}

}
