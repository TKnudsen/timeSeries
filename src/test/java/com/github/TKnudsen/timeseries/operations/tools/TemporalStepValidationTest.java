package com.github.TKnudsen.timeseries.operations.tools;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.github.TKnudsen.ComplexDataObject.data.time.TimeDuration;
import com.github.TKnudsen.ComplexDataObject.data.time.TimeQuantization;
import com.github.TKnudsen.timeseries.data.univariate.TimeSeriesUnivariate;
import com.github.TKnudsen.timeseries.operations.preprocessing.multivariate.Equidistance;
import com.github.TKnudsen.timeseries.operations.preprocessing.univariate.LinearInterpolation;
import com.github.TKnudsen.timeseries.operations.preprocessing.univariate.TemporalQuantization;
import com.github.TKnudsen.timeseries.operations.transformations.EquidistanceProvider;
import com.github.TKnudsen.timeseries.operations.transformations.EquidistanceProvider.ValueAscertainType;
import com.github.TKnudsen.timeseries.operations.transformations.descriptors.univariate.FourierTransformDescriptor;
import com.github.TKnudsen.timeseries.operations.transformations.descriptors.univariate.PiecewiseAggregateApproximationDescriptor;

/**
 * <p>
 * Rejects non-positive active temporal steps and preserves existing resampling endpoints and Fourier outputs.
 * </p>
 *
 * @version 1.0
 * @since 2026
 */
public class TemporalStepValidationTest {
	@Test
	public void rejectsNonPositiveStepsAtConstruction() {
		for (long step : new long[] { 0, -1 }) {
			assertThrows(IllegalArgumentException.class, () -> new LinearInterpolation(duration(step)));
			assertThrows(IllegalArgumentException.class, () -> new TemporalQuantization(duration(step)));
			assertThrows(IllegalArgumentException.class, () -> new EquidistanceProvider(duration(step), ValueAscertainType.LAST_EXISTING));
			assertThrows(IllegalArgumentException.class, () -> new PiecewiseAggregateApproximationDescriptor(duration(step)));
			assertThrows(IllegalArgumentException.class, () -> new Equidistance(false, false, step, true));
		}
	}

	@Test
	public void invalidSettersLeaveExistingStepsUsable() {
		var interpolation = new LinearInterpolation(duration(5));
		var quantization = new TemporalQuantization(duration(5));
		var paa = new PiecewiseAggregateApproximationDescriptor(duration(5));
		var multivariate = new Equidistance(false, false, 5, true);
		for (long step : new long[] { 0, -1 }) {
			assertThrows(IllegalArgumentException.class, () -> interpolation.setTimeDuration(duration(step)));
			assertThrows(IllegalArgumentException.class, () -> quantization.setQuantization(duration(step)));
			assertThrows(IllegalArgumentException.class, () -> paa.setQuantization(duration(step)));
			assertThrows(IllegalArgumentException.class, () -> multivariate.setQuantization(step));
		}
		assertEquals(5, interpolation.getTimeDuration().getDuration());
		assertEquals(5, quantization.getQuantization().getDuration());
		assertEquals(5, paa.getQuantization().getDuration());
		assertEquals(5, multivariate.getQuantization());
	}

	@Test(timeout = 1000)
	public void mutatedInterpolationDurationIsRejectedBeforeChangingData() {
		var step = duration(5);
		var interpolation = new LinearInterpolation(step);
		step.setTypeFactor(0);
		var source = source();
		assertThrows(IllegalArgumentException.class, () -> interpolation.process(List.of(source)));
		assertEquals(List.of(0L, 10L), source.getTimestamps());
	}

	@Test(timeout = 1000)
	public void mutatedQuantizationAndDescriptorStepsAreRejected() {
		var step = duration(5);
		var quantization = new TemporalQuantization(step);
		var paa = new PiecewiseAggregateApproximationDescriptor(step);
		var resampling = new EquidistanceProvider(step, ValueAscertainType.LAST_EXISTING);
		step.setTypeFactor(0);
		assertThrows(IllegalArgumentException.class, () -> quantization.process(List.of(source())));
		assertThrows(IllegalArgumentException.class, () -> paa.transform(source()));
		assertThrows(IllegalArgumentException.class, () -> resampling.transform(source()));
	}

	@Test
	public void automaticQuantizationMayStillUseAnUnusedZeroPlaceholder() {
		var automatic = new Equidistance(false, false, false, 0, true);
		assertEquals(0, automatic.getQuantization());
	}

	@Test
	public void validInterpolationStillFillsTheGap() {
		var source = source();
		new LinearInterpolation(duration(5)).process(List.of(source));
		assertEquals(List.of(0L, 5L, 10L), source.getTimestamps());
		assertEquals(List.of(0d, 5d, 10d), source.getValues());
	}

	@Test
	public void existingEndpointPoliciesRemainUnchanged() {
		var linear = new EquidistanceProvider(duration(5), ValueAscertainType.LINEAR_INTERPOLATION).transform(source()).getFirst();
		assertEquals(List.of(0L, 5L), linear.getTimestamps());
		var previous = new EquidistanceProvider(duration(5), ValueAscertainType.LAST_EXISTING).transform(source()).getFirst();
		assertEquals(List.of(0L, 5L, 10L), previous.getTimestamps());
		var overshoot = new EquidistanceProvider(duration(6), ValueAscertainType.LAST_EXISTING).transform(source()).getFirst();
		assertEquals(List.of(0L, 6L, 12L), overshoot.getTimestamps());
		assertEquals(List.of(0d, 0d, 10d), overshoot.getValues());
	}

	@Test
	public void existingFourierCoefficientsRemainUnchanged() {
		var descriptor = new FourierTransformDescriptor(2);
		descriptor.setUseRealFeatures(true);
		descriptor.setUseImaginaryFeatures(false);
		var constant = new TimeSeriesUnivariate(List.of(0L, 1L, 2L, 3L), List.of(1d, 1d, 1d, 1d));
		assertArrayEquals(new double[] { 4 / Math.sqrt(3), 1 / Math.sqrt(3) },
				descriptor.transform(constant).getFirst().getVector(), 1e-12);
	}

	private static TimeSeriesUnivariate source() {
		return new TimeSeriesUnivariate(new ArrayList<>(List.of(0L, 10L)), new ArrayList<>(List.of(0d, 10d)));
	}

	private static TimeDuration duration(long value) {
		return new TimeDuration(TimeQuantization.MILLISECONDS, value);
	}
}
