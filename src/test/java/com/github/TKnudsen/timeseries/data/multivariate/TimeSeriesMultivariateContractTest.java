package com.github.TKnudsen.timeseries.data.multivariate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import org.junit.Test;

import com.github.TKnudsen.timeseries.data.univariate.TimeSeriesUnivariate;

/**
 * <p>
 * Verifies multivariate row iteration, channel matrix compatibility and aligned observations.
 * </p>
 *
 * @version 1.0
 * @since 2026
 */
public class TimeSeriesMultivariateContractTest {
	@Test
	public void iterationReturnsRowsAndPreservesTheChannelMajorValuesMatrix() {
		var series = aligned();
		assertEquals(List.of(List.of(1d, 2d, 3d), List.of(10d, 20d, 30d)), series.getValues());
		var iterator = series.iterator();
		for (int i = 0; i < series.size(); i++) {
			assertTrue(iterator.hasNext());
			var entry = iterator.next();
			assertEquals(series.getTimestamp(i), entry.getKey().longValue());
			assertEquals(series.getValue(i), entry.getValue());
		}
		assertFalse(iterator.hasNext());
		assertThrows(NoSuchElementException.class, iterator::next);
		var detachedEntry = series.iterator().next();
		detachedEntry.setValue(List.of(-1d, -10d));
		assertEquals(List.of(1d, 10d), series.getValue(0));
	}

	@Test
	public void rejectsDifferentInteriorTimestampsDespiteMatchingBoundsAndSizes() {
		var first = channel(List.of(0L, 10L, 20L), 1d, 2d, 3d);
		var second = channel(List.of(0L, 15L, 20L), 10d, 20d, 30d);
		assertThrows(IllegalArgumentException.class, () -> new TimeSeriesMultivariate(List.of(first, second)));
	}

	@Test
	public void removingAllRowsMakesTheSeriesEmptyAndInsertionRestoresIt() {
		var series = aligned();
		assertFalse(series.isEmpty());
		for (int i = series.size() - 1; i >= 0; i--)
			series.removeTimeValue(i);
		assertEquals(0, series.size());
		assertTrue(series.isEmpty());
		assertFalse(series.iterator().hasNext());
		series.insert(30L, List.of(4d, 40d));
		assertFalse(series.isEmpty());
		assertEquals(List.of(4d, 40d), series.iterator().next().getValue());
	}

	@Test
	public void rowMutationsKeepBothChannelsSynchronized() {
		var series = aligned();
		series.insert(15L, List.of(2.5, 25d));
		series.replaceValue(1, List.of(7d, 70d));
		series.removeTimeValue(0);
		assertEquals(series.getTimeSeries(0).getTimestamps(), series.getTimeSeries(1).getTimestamps());
		assertEquals(List.of(7d, 70d), series.getValue(0));
		int count = 0;
		for (var entry : series)
			assertEquals(series.getValue(count++), entry.getValue());
		assertEquals(series.size(), count);
	}

	private static TimeSeriesMultivariate aligned() {
		return new TimeSeriesMultivariate(List.of(channel(List.of(0L, 10L, 20L), 1d, 2d, 3d),
				channel(List.of(0L, 10L, 20L), 10d, 20d, 30d)));
	}

	private static TimeSeriesUnivariate channel(List<Long> timestamps, Double... values) {
		return new TimeSeriesUnivariate(new ArrayList<>(timestamps), new ArrayList<>(List.of(values)));
	}
}
