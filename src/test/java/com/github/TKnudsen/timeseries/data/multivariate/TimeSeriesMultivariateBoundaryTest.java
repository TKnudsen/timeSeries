package com.github.TKnudsen.timeseries.data.multivariate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.github.TKnudsen.timeseries.data.univariate.TimeSeriesUnivariate;

/**
 * <p>
 * Verifies name lookup and empty-series behavior at multivariate channel boundaries.
 * </p>
 *
 * @version 1.0
 * @since 2026
 */
public class TimeSeriesMultivariateBoundaryTest {
	@Test
	public void lookupSkipsUnnamedChannelsWhenLookingForANamedChannel() {
		var first = channel();
		var second = channel();
		second.setName("Named");
		var series = new TimeSeriesMultivariate(new ArrayList<>(List.of(first, second)));
		assertSame(second, series.getTimeSeries("Named"));
		assertNull(series.getTimeSeries("Absent"));
	}

	@Test
	public void removingTheLastChannelLeavesAnEmptyZeroSizedSeries() {
		var series = new TimeSeriesMultivariate(new ArrayList<>(List.of(channel())));
		series.removeTimeSeries(0);
		assertTrue(series.isEmpty());
		assertEquals(0, series.getDimensionality());
		assertEquals(0, series.size());
		assertTrue(series.getValues().isEmpty());
	}

	@Test
	public void alignedTimestampLookupAgreesWithIndexedRows() {
		var series = new TimeSeriesMultivariate(new ArrayList<>(List.of(channel(), channel())));
		for (int i = 0; i < series.size(); i++)
			assertEquals(series.getValue(i), series.getValue(series.getTimestamp(i), false));
		assertEquals(List.of(1.5, 1.5), series.getValue(5L, true));
	}

	private static TimeSeriesUnivariate channel() {
		return new TimeSeriesUnivariate(new ArrayList<>(List.of(0L, 10L)), new ArrayList<>(List.of(1d, 2d)));
	}
}
