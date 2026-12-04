package org.smartregister.chw.mothermentor.util;

import org.joda.time.LocalDate;

/** An uninterrupted run of one strike type, reconstructed from finalized visit dates. */
public final class MotherMentorStrikeRun {
    public static final MotherMentorStrikeRun EMPTY = new MotherMentorStrikeRun(null, null);

    private final String type;
    private final LocalDate start;

    private MotherMentorStrikeRun(String type, LocalDate start) {
        this.type = type;
        this.start = start;
    }

    public MotherMentorStrikeRun advance(String type, LocalDate day) {
        if (type == null) return EMPTY;
        if (day == null || type.equals(this.type)) return this;
        return new MotherMentorStrikeRun(type, day);
    }

    public boolean hasElapsed(LocalDate day) {
        return start != null && day != null && !day.isBefore(start.plusMonths(3));
    }

    static LocalDate isoDate(String date) {
        if (date == null || !date.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) return null;
        try {
            return LocalDate.parse(date);
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }
}
