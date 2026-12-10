package com.lab.dto;


import com.lab.exceptions.ValidationException;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * A calendar period between two dates, both included.
 *
 * @param from the first day of the period
 * @param to   the last day of the period
 */
public record DataRange(LocalDate from, LocalDate to) {
    public DataRange {
        if (from == null || to == null)
            throw new ValidationException("Both dates must be given");
        if (from.isAfter(to))
            throw new ValidationException("The first date must not be after the second date");
    }

    /**
     * Checks whether a moment falls inside the period.
     *
     * @param moment the moment to check
     * @return true if the moment is on one of the days of the period
     */
    public boolean contains(LocalDateTime moment) {
        LocalDate day = moment.toLocalDate();
        return !day.isBefore(from) && !day.isAfter(to);
    }
}
