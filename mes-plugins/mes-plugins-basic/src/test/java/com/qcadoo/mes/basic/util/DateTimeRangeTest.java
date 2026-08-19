package com.qcadoo.mes.basic.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;

import org.joda.time.DateTime;
import org.joda.time.Interval;
import org.junit.Test;

import com.qcadoo.commons.dateTime.TimeRange;

public class DateTimeRangeTest {

    private final DateTime from = new DateTime(2024, 5, 10, 8, 0);

    private final DateTime to = new DateTime(2024, 5, 10, 16, 0);

    @Test
    public void shouldCreateRangeFromDateTimes() {
        DateTimeRange range = new DateTimeRange(from, to);

        assertEquals(from, range.getFrom());
        assertEquals(to, range.getTo());
    }

    @Test
    public void shouldCreateRangeFromDates() {
        DateTimeRange range = new DateTimeRange(from.toDate(), to.toDate());

        assertEquals(from, range.getFrom());
        assertEquals(to, range.getTo());
    }

    @Test(expected = IllegalArgumentException.class)
    public void shouldThrowExceptionForNullLowerBound() {
        new DateTimeRange((DateTime) null, to);
    }

    @Test(expected = IllegalArgumentException.class)
    public void shouldThrowExceptionForNullUpperBound() {
        new DateTimeRange(from, (DateTime) null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void shouldThrowExceptionForNullLowerBoundDate() {
        new DateTimeRange((Date) null, to.toDate());
    }

    @Test(expected = IllegalArgumentException.class)
    public void shouldThrowExceptionForNullUpperBoundDate() {
        new DateTimeRange(from.toDate(), (Date) null);
    }

    @Test
    public void shouldCreateRangeFromTimeRangeWithinSameDay() {
        TimeRange timeRange = new TimeRange(new org.joda.time.LocalTime(8, 0), new org.joda.time.LocalTime(16, 0));

        DateTimeRange range = new DateTimeRange(new DateTime(2024, 5, 10, 0, 0), timeRange);

        assertEquals(new DateTime(2024, 5, 10, 8, 0), range.getFrom());
        assertEquals(new DateTime(2024, 5, 10, 16, 0), range.getTo());
    }

    @Test
    public void shouldCreateRangeFromTimeRangeCrossingMidnight() {
        TimeRange timeRange = new TimeRange(new org.joda.time.LocalTime(22, 0), new org.joda.time.LocalTime(6, 0));

        DateTimeRange range = new DateTimeRange(new DateTime(2024, 5, 10, 0, 0), timeRange);

        assertEquals(new DateTime(2024, 5, 10, 22, 0), range.getFrom());
        assertEquals(new DateTime(2024, 5, 11, 6, 0), range.getTo());
    }

    @Test
    public void shouldCheckContains() {
        DateTimeRange range = new DateTimeRange(from, to);

        assertTrue(range.contains(new DateTime(2024, 5, 10, 12, 0)));
        assertFalse(range.contains(new DateTime(2024, 5, 10, 17, 0)));
    }

    @Test
    public void shouldCheckIsBeforeAndIsAfter() {
        DateTimeRange range = new DateTimeRange(from, to);

        assertTrue(range.isBefore(new DateTime(2024, 5, 10, 17, 0)));
        assertFalse(range.isBefore(new DateTime(2024, 5, 10, 12, 0)));
        assertTrue(range.isAfter(new DateTime(2024, 5, 10, 7, 0)));
        assertFalse(range.isAfter(new DateTime(2024, 5, 10, 12, 0)));
    }

    @Test
    public void shouldTrimBeforeDateInsideRange() {
        DateTimeRange range = new DateTimeRange(from, to);
        DateTime middle = new DateTime(2024, 5, 10, 12, 0);

        DateTimeRange trimmed = range.trimBefore(middle);

        assertEquals(middle, trimmed.getFrom());
        assertEquals(to, trimmed.getTo());
    }

    @Test
    public void shouldTrimBeforeReturnNullWhenRangeIsBeforeDate() {
        DateTimeRange range = new DateTimeRange(from, to);

        assertNull(range.trimBefore(new DateTime(2024, 5, 10, 18, 0)));
    }

    @Test
    public void shouldTrimBeforeReturnSameRangeWhenDateIsBeforeRange() {
        DateTimeRange range = new DateTimeRange(from, to);

        assertEquals(range, range.trimBefore(new DateTime(2024, 5, 10, 6, 0)));
    }

    @Test
    public void shouldComputeDurations() {
        DateTimeRange range = new DateTimeRange(from, to);

        assertEquals(8 * 60 * 60 * 1000L, range.durationMillis());
        assertEquals(8 * 60L, range.durationInMins());
    }

    @Test
    public void shouldRemoveEqualRangeGiveEmptyResult() {
        DateTimeRange range = new DateTimeRange(from, to);

        assertTrue(range.remove(new DateTimeRange(from, to)).isEmpty());
    }

    @Test
    public void shouldRemoveContainedRangeAtStart() {
        DateTimeRange range = new DateTimeRange(from, to);
        DateTime middle = new DateTime(2024, 5, 10, 12, 0);

        Collection<? extends DateTimeRange> result = range.remove(new DateTimeRange(from, middle));

        assertEquals(1, result.size());
        assertEquals(new DateTimeRange(middle, to), result.iterator().next());
    }

    @Test
    public void shouldRemoveContainedRangeAtEnd() {
        DateTimeRange range = new DateTimeRange(from, to);
        DateTime middle = new DateTime(2024, 5, 10, 12, 0);

        Collection<? extends DateTimeRange> result = range.remove(new DateTimeRange(middle, to));

        assertEquals(1, result.size());
        assertEquals(new DateTimeRange(from, middle), result.iterator().next());
    }

    @Test
    public void shouldRemoveContainedRangeInMiddleSplitRange() {
        DateTimeRange range = new DateTimeRange(from, to);
        DateTime middleStart = new DateTime(2024, 5, 10, 10, 0);
        DateTime middleEnd = new DateTime(2024, 5, 10, 12, 0);

        List<DateTimeRange> result = new ArrayList<>(range.remove(new DateTimeRange(middleStart, middleEnd)));

        assertEquals(2, result.size());
        assertEquals(new DateTimeRange(from, middleStart), result.get(0));
        assertEquals(new DateTimeRange(middleEnd, to), result.get(1));
    }

    @Test
    public void shouldRemoveCoveringRangeGiveEmptyResult() {
        DateTimeRange range = new DateTimeRange(from, to);

        assertTrue(range.remove(new DateTimeRange(from.minusHours(1), to.plusHours(1))).isEmpty());
    }

    @Test
    public void shouldRemoveOverlappingRangeAtEnd() {
        DateTimeRange range = new DateTimeRange(from, to);
        DateTime overlapStart = new DateTime(2024, 5, 10, 14, 0);

        Collection<? extends DateTimeRange> result = range.remove(new DateTimeRange(overlapStart, to.plusHours(2)));

        assertEquals(1, result.size());
        assertEquals(new DateTimeRange(from, overlapStart), result.iterator().next());
    }

    @Test
    public void shouldRemoveOverlappingRangeAtStart() {
        DateTimeRange range = new DateTimeRange(from, to);
        DateTime overlapEnd = new DateTime(2024, 5, 10, 10, 0);

        Collection<? extends DateTimeRange> result = range.remove(new DateTimeRange(from.minusHours(2), overlapEnd));

        assertEquals(1, result.size());
        assertEquals(new DateTimeRange(overlapEnd, to), result.iterator().next());
    }

    @Test
    public void shouldRemoveDisjointRangeReturnOriginal() {
        DateTimeRange range = new DateTimeRange(from, to);

        Collection<? extends DateTimeRange> result = range.remove(new DateTimeRange(to.plusHours(1), to.plusHours(2)));

        assertEquals(1, result.size());
        assertEquals(range, result.iterator().next());
    }

    @Test
    public void shouldAddContainedRangeReturnOriginal() {
        DateTimeRange range = new DateTimeRange(from, to);

        Collection<? extends DateTimeRange> result = range
                .add(new DateTimeRange(from.plusHours(1), to.minusHours(1)));

        assertEquals(1, result.size());
        assertEquals(range, result.iterator().next());
    }

    @Test
    public void shouldAddCoveringRangeReturnOther() {
        DateTimeRange range = new DateTimeRange(from, to);
        DateTimeRange covering = new DateTimeRange(from.minusHours(1), to.plusHours(1));

        Collection<? extends DateTimeRange> result = range.add(covering);

        assertEquals(1, result.size());
        assertEquals(covering, result.iterator().next());
    }

    @Test
    public void shouldAddOverlappingRangeReturnUnion() {
        DateTimeRange range = new DateTimeRange(from, to);
        DateTimeRange overlapping = new DateTimeRange(to.minusHours(1), to.plusHours(2));

        Collection<? extends DateTimeRange> result = range.add(overlapping);

        assertEquals(1, result.size());
        assertEquals(new DateTimeRange(from, to.plusHours(2)), result.iterator().next());
    }

    @Test
    public void shouldAddDisjointRangeReturnBoth() {
        DateTimeRange range = new DateTimeRange(from, to);
        DateTimeRange disjoint = new DateTimeRange(to.plusHours(1), to.plusHours(2));

        Collection<? extends DateTimeRange> result = range.add(disjoint);

        assertEquals(2, result.size());
    }

    @Test
    public void shouldCompareByFromDate() {
        DateTimeRange earlier = new DateTimeRange(from, to);
        DateTimeRange later = new DateTimeRange(from.plusHours(1), to);

        assertTrue(earlier.compareTo(later) < 0);
        assertTrue(later.compareTo(earlier) > 0);
        assertEquals(0, earlier.compareTo(new DateTimeRange(from, to)));
    }

    @Test
    public void shouldImplementEqualsAndHashCode() {
        DateTimeRange range = new DateTimeRange(from, to);
        DateTimeRange same = new DateTimeRange(new Interval(from, to));

        assertTrue(range.equals(range));
        assertTrue(range.equals(same));
        assertEquals(range.hashCode(), same.hashCode());
        assertFalse(range.equals(null));
        assertFalse(range.equals("string"));
        assertFalse(range.equals(new DateTimeRange(from, to.plusHours(1))));
    }

}
