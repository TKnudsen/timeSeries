package com.github.TKnudsen.timeseries.operations.transformations.descriptors.univariate;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.github.TKnudsen.ComplexDataObject.data.features.Features;
import com.github.TKnudsen.ComplexDataObject.data.features.numericalData.NumericalFeatureVector;
import com.github.TKnudsen.timeseries.data.univariate.ITimeSeriesUnivariate;
import com.github.TKnudsen.timeseries.data.univariate.TimeSeriesUnivariate;

/**
 * <p>
 * Verifies that PIP descriptor parameter changes and alternatives control the actual point reduction.
 * </p>
 *
 * @version 1.0
 * @since 2026
 */
public class PerceptuallyImportantPointsDescriptorRegressionTest {

	@Test
	public void setterChangesTheActualReductionInBothDirections() {
		var descriptor = new PerceptuallyImporantPointsDescriptor(2);
		var source = source();
		for (int count : new int[] { 5, 3, 7, 2 }) {
			descriptor.setPipCount(count);
			assertEquals(count, descriptor.getPipCount());
			assertEquals(count, descriptor.transform(source).getFirst().getVector().length);
			assertArrayEquals(new PerceptuallyImporantPointsDescriptor(count).transform(source).getFirst().getVector(),
					descriptor.transform(source).getFirst().getVector(), 0);
		}
	}

	@Test
	public void rejectedSetterPreservesBothReportedAndEffectiveCount() {
		var descriptor = new PerceptuallyImporantPointsDescriptor(4);
		var source = source();
		double[] before = descriptor.transform(source).getFirst().getVector();
		for (int invalid : new int[] { -1, 0, 1 }) {
			assertThrows(IllegalArgumentException.class, () -> descriptor.setPipCount(invalid));
			assertEquals(4, descriptor.getPipCount());
			assertArrayEquals(before, descriptor.transform(source).getFirst().getVector(), 0);
		}
	}

	@Test
	public void alternativesAreUsableDescriptorsWithTheirOwnPointCounts() {
		var descriptor = new PerceptuallyImporantPointsDescriptor(4);
		var alternatives = descriptor.getAlternativeParameterizations(3);
		assertEquals(3, alternatives.size());
		List<Integer> counts = new ArrayList<>();
		for (var alternative : alternatives) {
			assertTrue(alternative instanceof PerceptuallyImporantPointsDescriptor);
			var pip = (PerceptuallyImporantPointsDescriptor) alternative;
			counts.add(pip.getPipCount());
			assertEquals(pip.getPipCount(), alternative.transform(source()).getFirst().getVector().length);
		}
		assertEquals(List.of(2, 8, 16), counts);
		assertEquals(4, descriptor.getPipCount());
		assertEquals(4, descriptor.transform(source()).getFirst().getVector().length);
	}

	@Test
	public void alternativesExcludeInvalidPointCountsAtTheMinimum() {
		var descriptor = new PerceptuallyImporantPointsDescriptor(2);
		var alternatives = descriptor.getAlternativeParameterizations(4);
		assertFalse(alternatives.isEmpty());
		for (var alternative : alternatives) {
			var pip = (PerceptuallyImporantPointsDescriptor) alternative;
			assertTrue(pip.getPipCount() >= 2);
			assertEquals(pip.getPipCount(), alternative.transform(source()).getFirst().getVector().length);
		}
		assertTrue(descriptor.getAlternativeParameterizations(0).isEmpty());
	}

	@Test
	public void changedCountPreservesFeatureLayoutMetadataAndSource() {
		var source = source();
		source.setName("PIP regression signal");
		var times = new ArrayList<>(source.getTimestamps());
		var values = new ArrayList<>(source.getValues());
		var descriptor = new PerceptuallyImporantPointsDescriptor(2);
		descriptor.setPipCount(5);
		NumericalFeatureVector vector = descriptor.transform(source).getFirst();
		assertSame(source, vector.getMaster());
		assertEquals(source.getName(), vector.getName());
		assertEquals(descriptor.getName(), vector.getAttribute("Descriptor"));
		assertEquals(times.getFirst(), vector.getAttribute("FirstTimestamp"));
		assertEquals(times.getLast(), vector.getAttribute("LastTimestamp"));
		assertEquals(5, vector.getVector().length);
		for (int i = 0; i < 5; i++)
			assertEquals(Features.DEFAULT_FEATURE_NAME_PREFIX + " " + (i + 1), vector.getFeature(i).getFeatureName());
		assertEquals(values.getFirst(), vector.getVector()[0], 0);
		assertEquals(values.getLast(), vector.getVector()[4], 0);
		assertEquals(times, source.getTimestamps());
		assertEquals(values, source.getValues());
	}

	@Test
	public void batchUsesTheUpdatedCountForEachInput() {
		var descriptor = new PerceptuallyImporantPointsDescriptor(2);
		descriptor.setPipCount(6);
		var vectors = descriptor.transform(List.<ITimeSeriesUnivariate>of(source(), source()));
		assertEquals(2, vectors.size());
		for (var vector : vectors)
			assertEquals(6, vector.getVector().length);
	}

	private static TimeSeriesUnivariate source() {
		List<Double> values = List.of(0d, 8d, -3d, 12d, 1d, -6d, 9d, 2d, -8d,
				5d, 14d, -1d, 7d, -4d, 11d, 3d, 0d);
		List<Long> times = new ArrayList<>();
		for (int i = 0; i < values.size(); i++)
			times.add(100L + i * 10L);
		return new TimeSeriesUnivariate(times, values);
	}
}
