package com.github.TKnudsen.timeseries.operations.preprocessing.uncertaintyMeasures.multivariate;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import com.github.TKnudsen.ComplexDataObject.data.uncertainty.Double.IValueUncertainty;
import com.github.TKnudsen.ComplexDataObject.data.uncertainty.distribution.IValueUncertaintyDistribution;
import com.github.TKnudsen.timeseries.data.multivariate.ITimeSeriesMultivariate;
import com.github.TKnudsen.timeseries.data.multivariate.TimeSeriesMultivariate;
import com.github.TKnudsen.timeseries.data.uncertainty.ITimeSeriesValueUncertaintyCalculationResult;
import com.github.TKnudsen.timeseries.data.univariate.ITimeSeriesUnivariate;
import com.github.TKnudsen.timeseries.data.univariate.TimeSeriesUnivariate;

/**
 * <p>
 * Verifies bounded pointwise modification scores, missing comparisons and distribution-mode consistency.
 * </p>
 *
 * @version 1.0
 * @since 2026
 */
public class RelativeValueDomainModificationMeasureTest {

	@Test
	public void scoresAbsoluteRelativeChangesAndSaturatesAtOne() {
		var original = series(10d, 10d, -10d, -10d, 10d, 10d);
		var processed = series(10d, 12d, -12d, -8d, 30d, -10d);
		assertArrayEquals(new double[] { 0, 0.2, 0.2, 0.2, 1, 1 },
				amounts(new RelativeValueDomainModificationMeasure().compute(original, processed), 0), 1e-14);
	}

	@Test
	public void constantModificationsDoNotDependOnTheirVariance() {
		var original = series(10d, 10d, 10d);
		var measure = new RelativeValueDomainModificationMeasure();
		assertArrayEquals(new double[] { 0, 0, 0 }, amounts(measure.compute(original, original), 0), 0);
		assertArrayEquals(new double[] { 0.2, 0.2, 0.2 }, amounts(measure.compute(original, series(12d, 12d, 12d)), 0), 1e-14);
		assertArrayEquals(new double[] { 1, 1, 1 }, amounts(measure.compute(original, series(30d, 30d, 30d)), 0), 0);
	}

	@Test
	public void zeroBaselinesSignedZerosAndExtremeFiniteValuesStayBounded() {
		var original = series(0d, -0d, 0d, -0d, Double.MAX_VALUE, -Double.MAX_VALUE,
				Double.MIN_VALUE, Double.MAX_VALUE, 1d);
		var processed = series(-0d, 0d, 1d, -1d, -Double.MAX_VALUE, Double.MAX_VALUE,
				2 * Double.MIN_VALUE, Double.MAX_VALUE / 2, 1 + 1e-10);
		assertArrayEquals(new double[] { 0, 0, 1, 1, 1, 1, 1, 0.5, Math.abs((1 + 1e-10) - 1) },
				amounts(new RelativeValueDomainModificationMeasure().compute(original, processed), 0), 1e-14);
	}

	@Test
	public void missingAndNonFiniteValuesAreMaximallyUncertainOnEitherSide() {
		for (Double missing : Arrays.asList(null, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)) {
			var original = series(missing, 10d, missing);
			var processed = series(10d, missing, missing);
			for (boolean distribution : new boolean[] { false, true })
				assertArrayEquals(new double[] { 1, 1, 1 }, amounts(
						new RelativeValueDomainModificationMeasure(distribution).compute(original, processed), 0), 0);
		}
	}

	@Test
	public void eachChannelAndInputUsesItsOwnMissingValueSentinel() {
		var original = multivariate(List.of("a", "b"), List.of(
				channel(List.of(0L, 1L, 2L), Arrays.asList(-99d, 10d, 10d), -99d),
				channel(List.of(0L, 1L, 2L), Arrays.asList(10d, -100d, 10d), -77d)));
		var processed = multivariate(List.of("a", "b"), List.of(
				channel(List.of(0L, 1L, 2L), Arrays.asList(10d, -88d, 12d), -88d),
				channel(List.of(0L, 1L, 2L), Arrays.asList(10d, -77d, 12d), -88d)));
		var result = new RelativeValueDomainModificationMeasure().compute(original, processed);
		assertArrayEquals(new double[] { 1, 1, 0.2 }, amounts(result, 0), 1e-14);
		assertArrayEquals(new double[] { 0, 0.23, 0.2 }, amounts(result, 1), 1e-14);
		// -77 is valid in the processed input: its sentinel is -88, so the score must be 0.23.
		var validSentinelNumber = new RelativeValueDomainModificationMeasure().compute(
				multivariate(List.of("a"), List.of(channel(List.of(0L), List.of(-99d), -77d))),
				multivariate(List.of("a"), List.of(channel(List.of(0L), List.of(-99d), -88d))));
		assertArrayEquals(new double[] { 0 }, amounts(validSentinelNumber, 0), 0);
	}

	@Test
	public void removedTimestampsStayInTheResultWithoutInterpolation() {
		var original = series(10d, 10d, 10d, 10d, 10d);
		var processed = multivariate(List.of("signal"), List.of(
				channel(List.of(1L, 3L, 6L), List.of(12d, 10d, 30d), null)));
		var result = new RelativeValueDomainModificationMeasure().compute(original, processed);
		assertEquals(List.of(0L, 1L, 2L, 3L, 4L), result.getValueUncertainties().getTimestamps());
		assertArrayEquals(new double[] { 1, 0.2, 1, 0, 1 }, amounts(result, 0), 1e-14);
	}

	@Test
	public void emptyProcessedOrOriginalSeriesAreHandledWithoutLosingChannels() {
		var original = series(10d, 20d);
		var empty = series(10d);
		empty.removeTimeValue(0);
		assertArrayEquals(new double[] { 1, 1 }, amounts(
				new RelativeValueDomainModificationMeasure().compute(original, empty), 0), 0);
		var result = new RelativeValueDomainModificationMeasure().compute(empty, original);
		assertTrue(result.getValueUncertainties().isEmpty());
	}

	@Test
	public void distributionModeRepresentsTheSameLocalScoreAndNoInventedSpread() {
		var original = series(10d, 10d, 10d, 0d, null);
		var processed = series(10d, 12d, 30d, 1d, 10d);
		var measure = new RelativeValueDomainModificationMeasure();
		var scalar = measure.compute(original, processed);
		assertFalse(measure.isCalculateDistributionUncertainty());
		measure.setCalculateDistributionUncertainty(true);
		assertTrue(measure.isCalculateDistributionUncertainty());
		var distribution = measure.compute(original, processed);
		assertArrayEquals(amounts(scalar, 0), amounts(distribution, 0), 0);
		var values = distribution.getValueUncertainties();
		for (int i = 0; i < values.size(); i++) {
			assertFalse(scalar.getValueUncertainties().getValue(i).getFirst() instanceof IValueUncertaintyDistribution);
			var value = (IValueUncertaintyDistribution) values.getValue(i).getFirst();
			double expected = scalar.getValueUncertainties().getValue(i).getFirst().getAmount();
			assertEquals(1, value.size());
			assertEquals(expected, value.getAmount(), 0);
			assertEquals(expected, value.getMedian(), 0);
			assertEquals(expected, value.getLowerBound(), 0);
			assertEquals(expected, value.getUpperBound(), 0);
			assertEquals(expected, value.getLowerQuartile(), 0);
			assertEquals(expected, value.getUpperQartile(), 0);
			assertEquals(0, value.getVariance(), 0);
			assertEquals(0, value.getStandardDeviation(), 0);
		}
		assertNotSame(values.getValue(0).getFirst(), values.getValue(1).getFirst());
		measure.setCalculateDistributionUncertainty(false);
		assertArrayEquals(amounts(scalar, 0), amounts(measure.compute(original, processed), 0), 0);
	}

	@Test
	public void legacySamplingRatesDoNotChangeTheExactResults() {
		var original = series(10d, 20d, 30d, 0d, 100d);
		var processed = series(11d, 10d, 60d, 1d, 100d);
		for (double rate : new double[] { 0.001, 0.4, 1 }) {
			var measure = new RelativeValueDomainModificationMeasure(rate);
			for (int run = 0; run < 5; run++)
				assertArrayEquals(new double[] { 0.1, 0.5, 1, 1, 0 }, amounts(measure.compute(original, processed), 0), 1e-14);
		}
	}

	@Test
	public void invalidSamplingRatesAreRejected() {
		for (Double rate : Arrays.asList(null, 0d, -0.1, 1.1, Double.NaN,
				Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY))
			assertThrows(IllegalArgumentException.class, () -> new RelativeValueDomainModificationMeasure(rate));
	}

	@Test
	public void incompatibleInputsAreRejectedAndTheLastResultIsPreserved() {
		var measure = new RelativeValueDomainModificationMeasure();
		var source = series(10d, 20d);
		var previous = measure.compute(source, source);
		assertThrows(IllegalArgumentException.class, () -> measure.compute(null, source));
		assertThrows(IllegalArgumentException.class, () -> measure.compute(source, null));
		var twoChannels = multivariate(List.of("signal", "other"), List.of(
				channel(List.of(0L, 1L), List.of(10d, 20d), null),
				channel(List.of(0L, 1L), List.of(10d, 20d), null)));
		assertThrows(IllegalArgumentException.class, () -> measure.compute(source, twoChannels));
		var reordered = multivariate(List.of("other", "signal"), List.of(
				channel(List.of(0L, 1L), List.of(10d, 20d), null),
				channel(List.of(0L, 1L), List.of(10d, 20d), null)));
		assertThrows(IllegalArgumentException.class, () -> measure.compute(twoChannels, reordered));
		assertSame(previous, measure.getTimeSeriesValueUncertainty());
	}

	@Test
	public void channelOrderSourceDataAndRelativeFlagArePreserved() {
		var original = multivariate(List.of("a", "b"), List.of(
				channel(List.of(0L, 1L), List.of(10d, 10d), null),
				channel(List.of(0L, 1L), List.of(20d, 20d), null)));
		var processed = multivariate(List.of("a", "b"), List.of(
				channel(List.of(0L, 1L), List.of(11d, 12d), null),
				channel(List.of(0L, 1L), List.of(30d, 40d), null)));
		var result = new RelativeValueDomainModificationMeasure().compute(original, processed);
		assertArrayEquals(new double[] { 0.1, 0.2 }, amounts(result, 0), 1e-14);
		assertArrayEquals(new double[] { 0.5, 1 }, amounts(result, 1), 1e-14);
		assertTrue(result.isRelative());
		assertEquals(List.of("a", "b"), original.getAttributeNames());
		assertEquals(List.of(List.of(10d, 10d), List.of(20d, 20d)), original.getValues());
		assertEquals(List.of(List.of(11d, 12d), List.of(30d, 40d)), processed.getValues());
		assertEquals(List.of(0L, 1L), original.getTimestamps());
	}

	private static TimeSeriesMultivariate series(Double... values) {
		List<Long> times = new ArrayList<>();
		for (int i = 0; i < values.length; i++)
			times.add((long) i);
		return multivariate(List.of("signal"), List.of(channel(times, Arrays.asList(values), null)));
	}

	private static TimeSeriesUnivariate channel(List<Long> times, List<Double> values, Double missing) {
		return new TimeSeriesUnivariate(new ArrayList<>(times), new ArrayList<>(values), missing);
	}

	private static TimeSeriesMultivariate multivariate(List<String> names, List<ITimeSeriesUnivariate> channels) {
		return new TimeSeriesMultivariate(channels, names);
	}

	private static double[] amounts(ITimeSeriesValueUncertaintyCalculationResult<List<IValueUncertainty>> result,
			int channel) {
		double[] amounts = new double[result.getValueUncertainties().size()];
		for (int i = 0; i < amounts.length; i++) {
			amounts[i] = result.getValueUncertainties().getValue(i).get(channel).getAmount();
			assertTrue(Double.isFinite(amounts[i]));
			assertTrue(amounts[i] >= 0 && amounts[i] <= 1);
		}
		return amounts;
	}
}
