package com.lab.dto;

import java.time.YearMonth;

/**
 * The number of friendships created in a calendar month.
 *
 * @param month the month, with its year
 * @param count how many friendships were created in this month
 */
public record MonthCount(YearMonth month, long count) {
}
