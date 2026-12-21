package com.github.TKnudsen.timeseries.operations.transformations.descriptors.univariate;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import java.util.List;

import org.junit.Test;

import com.github.TKnudsen.ComplexDataObject.data.time.TimeDuration;
import com.github.TKnudsen.ComplexDataObject.data.time.TimeQuantization;
import com.github.TKnudsen.timeseries.data.univariate.TimeSeriesUnivariate;

/**
 * <p>
 * Checks complete PAA bins, shared boundaries and irregular temporal weighting.
 * </p>
 *
 * @version 1.0
 * @since 2026
 */
public class PiecewiseAggregateApproximationDescriptorTest {
	@Test
	public void includesSharedBoundariesAndStopsAtTheLastSample() {
		var source = new TimeSeriesUnivariate(List.of(0L, 10L, 20L), List.of(0d, 10d, 20d));
		source.setName("Ramp");
		var descriptor = descriptor();
		var vector = descriptor.transform(source).getFirst();
		assertArrayEquals(new double[] { 5, 15 }, vector.getVector(), 1e-12);
		assertEquals("Ramp", vector.getName());
		assertEquals(descriptor.getName(), vector.getAttribute("Descriptor"));
		assertSame(source, vector.getMaster());
		assertEquals(List.of(0L, 10L, 20L), source.getTimestamps());
		assertEquals(List.of(0d, 10d, 20d), source.getValues());
	}

	@Test
	public void partialTrailingBinRemainsExcluded() {
		var source = new TimeSeriesUnivariate(List.of(0L, 10L, 20L, 25L), List.of(0d, 10d, 20d, 25d));
		assertArrayEquals(new double[] { 5, 15 }, descriptor().transform(source).getFirst().getVector(), 1e-12);
	}

	@Test
	public void irregularSamplesUseTrapezoidalMeansWithinEachBin() {
		var source = new TimeSeriesUnivariate(List.of(0L, 1L, 10L, 20L), List.of(0d, 10d, 10d, 0d));
		assertArrayEquals(new double[] { 9.5, 5 }, descriptor().transform(source).getFirst().getVector(), 1e-12);
	}

	@Test
	public void shortSeriesStillProducesNoCompleteBins() {
		var source = new TimeSeriesUnivariate(List.of(0L, 5L), List.of(0d, 5d));
		assertEquals(0, descriptor().transform(source).getFirst().getVector().length);
	}

	private static PiecewiseAggregateApproximationDescriptor descriptor() {
		return new PiecewiseAggregateApproximationDescriptor(new TimeDuration(TimeQuantization.MILLISECONDS, 10));
	}
}
