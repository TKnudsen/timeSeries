package com.github.TKnudsen.timeseries.operations.tools;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import com.github.TKnudsen.timeseries.data.univariate.TimeSeriesUnivariate;

/**
 * <p>
 * Verifies time-aligned Gaussian smoothing with missing observations and empty usable inputs.
 * </p>
 *
 * @version 1.0
 * @since 2026
 */
public class TimeSeriesGaussianSmootherTest {
	@Test
	public void ignoresNullNaNAndConfiguredSentinelsWithTheirTimestamps() {
		var smoother = new TimeSeriesGaussianSmoother(10);
		var evaluation = List.of(0L, 10L, 20L);
		var reference = new TimeSeriesUnivariate(new ArrayList<>(List.of(0L, 20L)),
				new ArrayList<>(List.of(1d, 3d)));
		var expected = smoother.smooth(reference, evaluation);
		for (Double missing : Arrays.asList(null, Double.NaN, -999d)) {
			var input = new TimeSeriesUnivariate(new ArrayList<>(evaluation),
					new ArrayList<>(Arrays.asList(1d, missing, 3d)), -999d);
			var actual = smoother.smooth(input);
			assertEquals(evaluation, actual.getTimestamps());
			for (int i = 0; i < evaluation.size(); i++)
				assertEquals(expected.getValue(i), actual.getValue(i), 1e-12);
			assertEquals(Arrays.asList(1d, missing, 3d), input.getValues());
		}
	}

	@Test
	public void allMissingAndEmptyInputsYieldUnknownValuesAtRequestedTimes() {
		var smoother = new TimeSeriesGaussianSmoother(10);
		var missing = new TimeSeriesUnivariate(new ArrayList<>(List.of(0L, 1L, 2L)),
				new ArrayList<>(Arrays.asList(null, Double.NaN, -999d)), -999d);
		var evaluation = List.of(0L, 5L, 10L);
		for (var input : List.of(missing, new TimeSeriesUnivariate(new ArrayList<>(), new ArrayList<>()))) {
			var actual = smoother.smooth(input, evaluation);
			assertEquals(evaluation, actual.getTimestamps());
			for (Double value : actual.getValues())
				assertTrue(Double.isNaN(value));
		}
		assertTrue(smoother.smooth(missing, List.of()).isEmpty());
	}

	@Test
	public void finiteInputRetainsGaussianWeighting() {
		var input = new TimeSeriesUnivariate(new ArrayList<>(List.of(0L, 10L)),
				new ArrayList<>(List.of(1d, 3d)));
		double neighborWeight = Math.exp(-0.5);
		var actual = new TimeSeriesGaussianSmoother(10).smooth(input);
		assertEquals((1 + 3 * neighborWeight) / (1 + neighborWeight), actual.getValue(0), 1e-12);
		assertEquals((3 + neighborWeight) / (1 + neighborWeight), actual.getValue(1), 1e-12);
	}
}
