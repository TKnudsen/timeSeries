package com.github.TKnudsen.timeseries.operations.tools;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.github.TKnudsen.timeseries.data.univariate.TimeSeriesUnivariate;

/**
 * <p>
 * Checks elapsed-time weighting and interpolated boundaries for interval means.
 * </p>
 *
 * @version 1.0
 * @since 2026
 */
public class TimeSeriesIntervalMeanTest {
	@Test
	public void irregularObservationsAreWeightedByElapsedTime() {
		var series = new TimeSeriesUnivariate(List.of(0L, 1L, 10L), List.of(0d, 10d, 10d));
		assertEquals(9.5, TimeSeriesTools.getValueFromInterval(series, 0, 10), 1e-12);
	}

	@Test
	public void croppedIntervalUsesInterpolatedBoundaryValues() {
		var series = new TimeSeriesUnivariate(List.of(0L, 10L, 100L), List.of(0d, 10d, 10d));
		assertEquals(9.375, TimeSeriesTools.getValueFromInterval(series, 5, 25), 1e-12);
		assertEquals(5, TimeSeriesTools.getValueFromInterval(series, 5, 5), 1e-12);
		assertEquals(List.of(0d, 10d, 10d), series.getValues());
	}

	@Test
	public void noUsableObservationsReturnNaN() {
		var series = new TimeSeriesUnivariate(new ArrayList<>(List.of(0L, 10L)),
				new ArrayList<>(List.of(-999d, -999d)), -999d);
		assertTrue(Double.isNaN(TimeSeriesTools.getValueFromInterval(series, 0, 10)));
	}

	@Test
	public void linearRampAndConstantSeriesRetainTheirExpectedMeans() {
		var ramp = new TimeSeriesUnivariate(List.of(0L, 10L, 20L), List.of(0d, 10d, 20d));
		assertEquals(10, TimeSeriesTools.getValueFromInterval(ramp, 0, 20), 1e-12);
		var constant = new TimeSeriesUnivariate(List.of(0L, 1L, 20L), List.of(4d, 4d, 4d));
		assertEquals(4, TimeSeriesTools.getValueFromInterval(constant, 0, 20), 1e-12);
	}
}
