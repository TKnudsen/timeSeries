package com.github.TKnudsen.timeseries.operations.transformations.descriptors.univariate;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import com.github.TKnudsen.timeseries.data.univariate.ITimeSeriesUnivariate;
import com.github.TKnudsen.timeseries.data.univariate.TimeSeriesUnivariate;

/**
 * <p>
 * Verifies Fourier normalization, reconstruction and descriptor compatibility for arbitrary signal lengths.
 * </p>
 *
 * @version 1.0
 * @since 2026
 */
public class FourierTransformDescriptorRegressionTest {

	private static final double TOLERANCE = 1e-10;

	@Test
	public void constantHasOnlyDcAndCarriesExplicitConventionMetadata() {
		for (int size : new int[] { 4, 5 }) {
			var descriptor = bothComponents(size);
			double[] values = new double[size];
			Arrays.fill(values, 1);
			var features = descriptor.transform(series(values)).getFirst();
			double[] expected = new double[2 * size];
			expected[0] = Math.sqrt(size);
			assertArrayEquals(expected, features.getVector(), TOLERANCE);
			assertEquals("UNITARY_DFT_V1", features.getAttribute("FourierConvention"));
			assertEquals(size, features.getAttribute("SampleCount"));
			assertEquals(5L, features.getAttribute("SamplingInterval"));
			for (int k = 0; k < size; k++) {
				assertEquals("FT coefficient " + (k + 1) + " (real)", features.getFeature(2 * k).getFeatureName());
				assertEquals("FT coefficient " + (k + 1) + " (imaginary)",
						features.getFeature(2 * k + 1).getFeatureName());
			}
			assertValues(values, descriptor.invertFT(5, size));
		}
	}

	@Test
	public void sineCosineAndNyquistHaveExpectedSignsAndAmplitudes() {
		for (int size : new int[] { 8, 9 }) {
			double[] signal = new double[size];
			for (int i = 0; i < size; i++)
				signal[i] = 2 + 3 * Math.cos(2 * Math.PI * i / size) + 4 * Math.sin(2 * Math.PI * i / size);
			double[] expected = new double[2 * size];
			expected[0] = 2 * Math.sqrt(size);
			expected[2] = expected[2 * (size - 1)] = 1.5 * Math.sqrt(size);
			expected[3] = -2 * Math.sqrt(size);
			expected[2 * size - 1] = 2 * Math.sqrt(size);
			assertArrayEquals(expected, bothComponents(size).transform(series(signal)).getFirst().getVector(), TOLERANCE);
		}
		for (int size : new int[] { 6, 8 }) {
			double[] alternating = new double[size];
			for (int i = 0; i < size; i++)
				alternating[i] = i % 2 == 0 ? 1 : -1;
			var descriptor = bothComponents(size / 2 + 1);
			var coefficients = descriptor.transform(series(alternating)).getFirst().getVector();
			assertEquals(Math.sqrt(size), coefficients[size], TOLERANCE);
			assertValues(alternating, descriptor.invertFT(1, size));
		}
	}

	@Test
	public void fullSpectrumPreservesEnergyAndReconstructsPowerOfTwoAndOtherLengths() {
		for (int size : new int[] { 2, 3, 4, 5, 6, 7, 8, 10, 13, 32 }) {
			double[] signal = new double[size];
			for (int i = 0; i < size; i++)
				signal[i] = Math.sin(0.73 * i) + i * 0.25 - 1;
			var source = series(signal);
			var originalTimes = new ArrayList<>(source.getTimestamps());
			var descriptor = bothComponents(size);
			double[] coefficients = descriptor.transform(source).getFirst().getVector();
			assertEquals(energy(signal), energy(coefficients), TOLERANCE);
			assertValues(signal, descriptor.invertFT(7, size));
			assertEquals(0L, descriptor.invertFT(7, size).getTimestamp(0));
			assertEquals(7L * (size - 1), descriptor.invertFT(7, size).getTimestamp(size - 1));
			assertValues(signal, source);
			assertEquals(originalTimes, source.getTimestamps());
		}
	}

	@Test
	public void truncatedSpectrumRestoresConjugatesButDropsUnretainedFrequencyPairs() {
		for (int size : new int[] { 8, 9 }) {
			double[] signal = new double[size];
			double[] lowFrequency = new double[size];
			for (int i = 0; i < size; i++) {
				lowFrequency[i] = 2 + 3 * Math.cos(2 * Math.PI * i / size) + 4 * Math.sin(2 * Math.PI * i / size);
				signal[i] = lowFrequency[i] + 5 * Math.cos(6 * Math.PI * i / size);
			}
			var descriptor = new FourierTransformDescriptor(2);
			descriptor.transform(series(signal));
			assertValues(lowFrequency, descriptor.invertFT(1, size));
			var nonRedundant = new FourierTransformDescriptor(size / 2 + 1);
			nonRedundant.transform(series(signal));
			assertValues(signal, nonRedundant.invertFT(1, size));
		}
	}

	@Test
	public void flagsPreserveDefaultsInterleavingAndCachedInverseComponents() {
		var descriptor = new FourierTransformDescriptor(3);
		assertFalse(descriptor.isUseRealFeatures());
		assertTrue(descriptor.isUseImaginaryFeatures());
		var source = series(1, -2, 3, 4, 5);
		var all = bothComponents(3).transform(source).getFirst().getVector();
		var imaginary = descriptor.transform(source).getFirst().getVector();
		for (int i = 0; i < 3; i++)
			assertEquals(all[2 * i + 1], imaginary[i], TOLERANCE);
		descriptor.setUseRealFeatures(true);
		descriptor.setUseImaginaryFeatures(false);
		var real = descriptor.transform(source).getFirst().getVector();
		for (int i = 0; i < 3; i++)
			assertEquals(all[2 * i], real[i], TOLERANCE);
		descriptor.setUseRealFeatures(false);
		assertEquals(0, descriptor.transform(source).getFirst().getVector().length);
		assertValues(new double[] { 1, -2, 3, 4, 5 }, descriptor.invertFT(1, 5));
	}

	@Test
	public void invalidCountsAreRejectedWithoutChangingTheParameter() {
		assertThrows(IllegalArgumentException.class, () -> new FourierTransformDescriptor(1));
		var descriptor = new FourierTransformDescriptor(2);
		assertThrows(IllegalArgumentException.class, () -> descriptor.setCoefficientCount(0));
		assertEquals(2, descriptor.getCoefficientCount());
		assertThrows(IllegalArgumentException.class, () -> descriptor.transform(series()));
		assertThrows(IllegalArgumentException.class, () -> descriptor.transform(series(1)));
		assertThrows(IllegalArgumentException.class, () -> new FourierTransformDescriptor(4).transform(series(1, 2, 3)));
	}

	@Test
	public void missingNonFiniteAndIrregularSignalsAreRejected() {
		var descriptor = new FourierTransformDescriptor(2);
		for (Double invalid : new Double[] { null, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY }) {
			var source = new TimeSeriesUnivariate(List.of(0L, 5L, 10L), Arrays.asList(1d, invalid, 3d));
			assertThrows(IllegalArgumentException.class, () -> descriptor.transform(source));
		}
		var sentinel = new TimeSeriesUnivariate(List.of(0L, 5L, 10L), List.of(1d, -999d, 3d), -999d);
		assertThrows(IllegalArgumentException.class, () -> descriptor.transform(sentinel));
		var irregular = new TimeSeriesUnivariate(List.of(0L, 5L, 11L), List.of(1d, 2d, 3d));
		assertThrows(IllegalArgumentException.class, () -> descriptor.transform(irregular));
		var overflow = new TimeSeriesUnivariate(List.of(Long.MIN_VALUE, Long.MAX_VALUE), List.of(1d, 2d));
		assertThrows(IllegalArgumentException.class, () -> descriptor.transform(overflow));
	}

	@Test
	public void inverseRejectsDifferentLengthAndInvalidOutputTimestamps() {
		var descriptor = new FourierTransformDescriptor(2);
		descriptor.transform(series(1, 2, 3, 4));
		assertThrows(IllegalArgumentException.class, () -> descriptor.invertFT(1, 3));
		assertThrows(IllegalArgumentException.class, () -> descriptor.invertFT(0, 4));
		assertThrows(IllegalArgumentException.class, () -> descriptor.invertFT(-1, 4));
		assertThrows(IllegalArgumentException.class, () -> descriptor.invertFT(Long.MAX_VALUE, 4));
	}

	@Test
	public void nullInputsAndFailedTransformsPreserveTheLastSuccessfulInverse() {
		var descriptor = new FourierTransformDescriptor(2);
		assertNull(descriptor.invertFT(1, 4));
		assertNull(descriptor.transform((ITimeSeriesUnivariate) null));
		assertNull(descriptor.transform((List<ITimeSeriesUnivariate>) null));
		descriptor.transform(series(1, 2, 3));
		descriptor.setCoefficientCount(4);
		assertThrows(IllegalArgumentException.class, () -> descriptor.transform(series(1, 2, 3)));
		assertNull(descriptor.transform((ITimeSeriesUnivariate) null));
		assertValues(new double[] { 1, 2, 3 }, descriptor.invertFT(1, 3));
	}

	@Test
	public void alternativesRetainFeatureFlagsAndValidCoefficientCounts() {
		var descriptor = new FourierTransformDescriptor(10);
		descriptor.setUseRealFeatures(true);
		descriptor.setUseImaginaryFeatures(false);
		var alternatives = descriptor.getAlternativeParameterizations(3);
		assertFalse(alternatives.isEmpty());
		for (var alternative : alternatives) {
			var fourier = (FourierTransformDescriptor) alternative;
			assertTrue(fourier.getCoefficientCount() >= 2);
			assertTrue(fourier.isUseRealFeatures());
			assertFalse(fourier.isUseImaginaryFeatures());
		}
		assertTrue(new FourierTransformDescriptor(2).getAlternativeParameterizations(4).stream()
				.allMatch(d -> ((FourierTransformDescriptor) d).getCoefficientCount() >= 2));
	}

	@Test
	public void batchKeepsInputOrderAndCachesTheLastSignal() {
		var descriptor = bothComponents(2);
		var batch = descriptor.transform(List.of(series(1, 1), series(2, 2)));
		assertEquals(2, batch.size());
		assertArrayEquals(new double[] { Math.sqrt(2), 0, 0, 0 }, batch.get(0).getVector(), TOLERANCE);
		assertArrayEquals(new double[] { 2 * Math.sqrt(2), 0, 0, 0 }, batch.get(1).getVector(), TOLERANCE);
		assertValues(new double[] { 2, 2 }, descriptor.invertFT(1, 2));
	}

	private static FourierTransformDescriptor bothComponents(int count) {
		var descriptor = new FourierTransformDescriptor(count);
		descriptor.setUseRealFeatures(true);
		return descriptor;
	}

	private static TimeSeriesUnivariate series(double... values) {
		List<Long> timestamps = new ArrayList<>();
		List<Double> observations = new ArrayList<>();
		for (int i = 0; i < values.length; i++) {
			timestamps.add(100L + 5L * i);
			observations.add(values[i]);
		}
		return new TimeSeriesUnivariate(timestamps, observations);
	}

	private static double energy(double[] values) {
		return Arrays.stream(values).map(value -> value * value).sum();
	}

	private static void assertValues(double[] expected, ITimeSeriesUnivariate actual) {
		assertArrayEquals(expected, actual.getValues().stream().mapToDouble(Double::doubleValue).toArray(), TOLERANCE);
	}
}
