package com.github.TKnudsen.timeseries.operations.preprocessing.univariate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import com.github.TKnudsen.timeseries.data.univariate.TimeSeriesUnivariate;

/**
 * <p>
 * Verifies bounded missing-value replacement, including unchanged replacement values.
 * </p>
 *
 * @version 1.0
 * @since 2026
 */
public class MissingValueReplacerTest {
	@Test(timeout = 1000)
	public void replacingNaNWithNaNTerminates() {
		var series = series(1d, Double.NaN, Double.NaN);
		new MissingValueReplacer(Double.NaN, Double.NaN).process(List.of(series));
		assertEquals(3, series.size());
		assertEquals(1d, series.getValue(0), 0);
		assertTrue(Double.isNaN(series.getValue(1)));
		assertTrue(Double.isNaN(series.getValue(2)));
	}

	@Test(timeout = 1000)
	public void replacingSentinelWithItselfTerminates() {
		var series = series(-999d, 2d, -999d);
		new MissingValueReplacer(-999d, -999d).process(List.of(series));
		assertEquals(List.of(-999d, 2d, -999d), series.getValues());
	}

	@Test
	public void replacesConsecutiveMissingValuesWithoutSkippingSamples() {
		var series = series(null, -999d, -999d, 4d);
		new MissingValueReplacer(-999d, 0d).process(List.of(series));
		assertEquals(List.of(0d, 0d, 0d, 4d), series.getValues());
		assertEquals(List.of(0L, 1L, 2L, 3L), series.getTimestamps());
	}

	private static TimeSeriesUnivariate series(Double... values) {
		List<Long> timestamps = new ArrayList<>();
		for (int i = 0; i < values.length; i++)
			timestamps.add((long) i);
		return new TimeSeriesUnivariate(timestamps, new ArrayList<>(Arrays.asList(values)));
	}
}
