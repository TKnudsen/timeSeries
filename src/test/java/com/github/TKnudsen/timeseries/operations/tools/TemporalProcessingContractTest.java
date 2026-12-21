package com.github.TKnudsen.timeseries.operations.tools;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import org.junit.Test;

import com.github.TKnudsen.ComplexDataObject.data.time.TimeDuration;
import com.github.TKnudsen.ComplexDataObject.data.time.TimeQuantization;
import com.github.TKnudsen.timeseries.data.univariate.TimeSeriesUnivariate;
import com.github.TKnudsen.timeseries.operations.preprocessing.univariate.LinearInterpolation;
import com.github.TKnudsen.timeseries.operations.preprocessing.univariate.TemporalQuantization;

/**
 * <p>
 * Checks temporal processing against analytical signals, causal invariants and independent weighted sums.
 * </p>
 *
 * @version 1.0
 * @since 2026
 */
public class TemporalProcessingContractTest {
	@Test
	public void interpolationReproducesAnAnalyticalRampAtEpochScaleTimestamps() {
		long origin = 1_700_000_000_000L;
		var series = series(List.of(origin, origin + 30, origin + 100), List.of(3d, 63d, 203d));
		for (int offset = 0; offset <= 100; offset++) {
			assertEquals(3 + 2d * offset, series.getValue(origin + offset, true), 1e-12);
			assertEquals(3 + 2d * offset, TimeSeriesTools.getInterpolatedValue(series, origin + offset), 1e-12);
		}
	}

	@Test
	public void interpolationHelpersReturnUnknownForNullAndNaNAnchors() {
		for (Double missing : Arrays.asList(null, Double.NaN)) {
			var series = series(List.of(0L, 10L), Arrays.asList(missing, 2d));
			assertTrue(Double.isNaN(TimeSeriesTools.getInterpolatedValue(series, 5L)));
		}
	}

	@Test
	public void timestampNeighborsBracketQueriesAndRejectExtrapolation() {
		var series = series(List.of(0L, 10L, 20L), List.of(0d, 1d, 2d));
		assertEquals(List.of(10L, 10L), TimeSeriesTools.getNearestTimeStampNeighbors(series, 10L));
		assertEquals(List.of(10L, 20L), TimeSeriesTools.getNearestTimeStampNeighbors(series, 15L));
		assertTrue(TimeSeriesTools.getNearestTimeStampNeighbors(series, -1L).isEmpty());
		assertThrows(IndexOutOfBoundsException.class, () -> TimeSeriesTools.getInterpolatedValue(series, 21L));
	}

	@Test
	public void cropStrategiesDistinguishEnclosingSamplesInteriorSamplesAndInterpolation() {
		var source = series(List.of(0L, 10L, 20L, 30L), List.of(0d, 10d, 20d, 30d));
		var outer = TimeSeriesTools.getSubsequence(source, 5, 25, TemporalCropStrategy.NextOuter);
		var inner = TimeSeriesTools.getSubsequence(source, 5, 25, TemporalCropStrategy.NextInner);
		var exact = TimeSeriesTools.getSubsequence(source, 5, 25, TemporalCropStrategy.ExactInterpolation);
		assertEquals(List.of(0L, 10L, 20L, 30L), outer.getTimestamps());
		assertEquals(List.of(10L, 20L), inner.getTimestamps());
		assertEquals(List.of(5L, 10L, 20L, 25L), exact.getTimestamps());
		assertEquals(List.of(5d, 10d, 20d, 25d), exact.getValues());
		assertEquals(List.of(0L, 10L, 20L, 30L), source.getTimestamps());
	}

	@Test
	public void croppingHandlesEmptyInteriorDisjointAndSinglePointIntervals() {
		var source = series(List.of(0L, 10L, 20L), List.of(0d, 10d, 20d));
		assertNull(TimeSeriesTools.getSubsequence(source, 11, 19, TemporalCropStrategy.NextInner));
		assertNull(TimeSeriesTools.getSubsequence(source, 21, 30, TemporalCropStrategy.NextOuter));
		var point = TimeSeriesTools.getSubsequence(source, 15, 15, TemporalCropStrategy.ExactInterpolation);
		assertEquals(List.of(15L), point.getTimestamps());
		assertEquals(List.of(15d), point.getValues());
		assertThrows(IllegalArgumentException.class,
				() -> TimeSeriesTools.getSubsequence(source, 20, 10, TemporalCropStrategy.NextOuter));
	}

	@Test
	public void strictCroppingRequiresActualEndpointSamples() {
		var source = series(List.of(0L, 10L, 20L), List.of(0d, 10d, 20d));
		assertThrows(IllegalArgumentException.class, () -> TimeSeriesTools.getSubsequence(source, 5, 15, true));
		assertEquals(List.of(0L, 10L), TimeSeriesTools.getSubsequence(source, 0, 10, true).getTimestamps());
	}

	@Test
	public void movingAverageMatchesIndependentTriangularWeightingWithMissingObservations() {
		var timestamps = List.of(0L, 3L, 8L, 14L, 20L);
		var random = new Random(4517);
		for (boolean future : new boolean[] { false, true }) {
			for (int trial = 0; trial < 20; trial++) {
				var values = new ArrayList<Double>();
				for (int i = 0; i < timestamps.size(); i++)
					values.add(trial % 4 == 0 && i == 2 ? Double.NaN : random.nextDouble() * 10);
				var actual = series(timestamps, values);
				TimeSeriesTools.calculateMovingAverageTimeSensitive(actual, 11L, future);
				for (int i = 0; i < timestamps.size(); i++) {
					double total = 0, weights = 0;
					for (int k = 0; k < timestamps.size(); k++) {
						if ((!future && k > i) || Double.isNaN(values.get(k)))
							continue;
						double weight = Math.max(0, 1 - Math.abs(timestamps.get(k) - timestamps.get(i)) / 11d);
						total += weight * values.get(k);
						weights += weight;
					}
					assertEquals(total / weights, actual.getValue(i), 1e-12);
				}
			}
		}
	}

	@Test
	public void causalSmoothingDoesNotDependOnFutureObservations() {
		var timestamps = List.of(0L, 5L, 10L, 15L);
		var first = series(timestamps, List.of(1d, 2d, 3d, 4d));
		var changed = series(timestamps, List.of(1d, 2d, 3d, 1_000_000d));
		TimeSeriesTools.calculateMovingAverageTimeSensitive(first, 20L, false);
		TimeSeriesTools.calculateMovingAverageTimeSensitive(changed, 20L, false);
		for (int i = 0; i < 3; i++)
			assertEquals(first.getValue(i), changed.getValue(i), 0);
	}

	@Test
	public void singlePointSmoothingMatchesFullSmoothingAndUsesPrecedingSamples() {
		var timestamps = List.of(0L, 5L, 20L);
		var values = List.of(1d, 3d, 9d);
		for (boolean future : new boolean[] { false, true }) {
			var raw = series(timestamps, values);
			var full = series(timestamps, values);
			TimeSeriesTools.calculateMovingAverageTimeSensitive(full, 11L, future);
			for (long query : new long[] { -10, 0, 4, 5, 19, 20, 30 }) {
				int index = query < 5 ? 0 : query < 20 ? 1 : 2;
				assertEquals(full.getValue(index),
						TimeSeriesTools.movingAverageTimeSensitiveAt(raw, 11L, future, query), 1e-12);
			}
			assertEquals(values, raw.getValues());
		}
	}

	@Test
	public void singlePointSmoothingSkipsMissingValuesAndReturnsUnknownWithoutUsableSamples() {
		var timestamps = List.of(0L, 5L, 20L);
		for (Double missing : Arrays.asList(null, Double.NaN, -999d)) {
			var values = Arrays.asList(1d, missing, 9d);
			var raw = new TimeSeriesUnivariate(new ArrayList<>(timestamps), new ArrayList<>(values), -999d);
			for (boolean future : new boolean[] { false, true }) {
				assertEquals(1, TimeSeriesTools.movingAverageTimeSensitiveAt(raw, 11L, future, 5L), 1e-12);
				assertEquals(9, TimeSeriesTools.movingAverageTimeSensitiveAt(raw, 11L, future, 20L), 1e-12);
			}
			assertEquals(values, raw.getValues());
		}
		var missing = new TimeSeriesUnivariate(new ArrayList<>(timestamps),
				new ArrayList<>(Arrays.asList(null, Double.NaN, -999d)), -999d);
		for (boolean future : new boolean[] { false, true })
			assertTrue(Double.isNaN(TimeSeriesTools.movingAverageTimeSensitiveAt(missing, 100L, future, 5L)));
	}

	@Test
	public void singlePointSmoothingHandlesEmptyInputAndRejectsInvalidArguments() {
		assertTrue(Double.isNaN(TimeSeriesTools.movingAverageTimeSensitiveAt(
				series(List.of(), List.of()), 11L, false, 0L)));
		assertThrows(NullPointerException.class,
				() -> TimeSeriesTools.movingAverageTimeSensitiveAt(null, 11L, false, 0L));
		var raw = series(List.of(0L), List.of(1d));
		for (long invalid : new long[] { 0, -1 })
			assertThrows(IllegalArgumentException.class,
					() -> TimeSeriesTools.movingAverageTimeSensitiveAt(raw, invalid, false, 0L));
	}

	@Test
	public void gapInterpolationAndQuantizationPreserveAnAnalyticalRamp() {
		var interpolated = series(List.of(0L, 7L, 20L), List.of(1d, 15d, 41d));
		new LinearInterpolation(new TimeDuration(TimeQuantization.MILLISECONDS, 5)).process(List.of(interpolated));
		for (int i = 0; i < interpolated.size(); i++)
			assertEquals(1 + 2d * interpolated.getTimestamp(i), interpolated.getValue(i), 1e-12);
		var quantized = series(List.of(0L, 3L, 11L, 20L), List.of(1d, 7d, 23d, 41d));
		new TemporalQuantization(new TimeDuration(TimeQuantization.MILLISECONDS, 5)).process(List.of(quantized));
		assertEquals(List.of(0L, 5L, 10L, 15L, 20L), quantized.getTimestamps());
		assertEquals(List.of(1d, 11d, 21d, 31d, 41d), quantized.getValues());
	}

	@Test
	public void intervalMeansOfLinearSignalsMatchAnalyticalIntegrals() {
		var source = series(List.of(0L, 3L, 17L, 100L), List.of(4d, 10d, 38d, 204d));
		for (int start = 0; start < 75; start += 7) {
			int end = start + 20;
			assertEquals(4d + start + end, TimeSeriesTools.getValueFromInterval(source, start, end), 1e-12);
		}
	}

	private static TimeSeriesUnivariate series(List<Long> timestamps, List<Double> values) {
		return new TimeSeriesUnivariate(new ArrayList<>(timestamps), new ArrayList<>(values), Double.NaN);
	}
}
