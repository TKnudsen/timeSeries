package com.github.TKnudsen.timeseries.operations.tools;

import static org.junit.Assert.assertEquals;

import java.util.List;

import org.apache.commons.math3.stat.descriptive.DescriptiveStatistics;
import org.junit.Test;

/**
 * <p>
 * Checks statistics after inherited mutations and direct population through Commons Math.
 * </p>
 *
 * @version 1.0
 * @since 2026
 */
public class TimeSeriesStatisticsTest {
	@Test
	public void statisticsFollowClearAndRefill() {
		var actual = new TimeSeriesStatistics(List.of(1d, 2d, 3d));
		var expected = new DescriptiveStatistics(new double[] { 1, 2, 3 });
		assertStatistics(expected, actual);
		actual.clear();
		expected.clear();
		assertStatistics(expected, actual);
		actual.addValue(8);
		expected.addValue(8);
		assertStatistics(expected, actual);
	}

	@Test
	public void statisticsFollowReplacementRemovalAndWindowChanges() {
		var actual = new TimeSeriesStatistics(List.of(1d, 2d, 3d, 4d));
		var expected = new DescriptiveStatistics(new double[] { 1, 2, 3, 4 });
		assertStatistics(expected, actual);
		actual.replaceMostRecentValue(10);
		expected.replaceMostRecentValue(10);
		assertStatistics(expected, actual);
		actual.removeMostRecentValue();
		expected.removeMostRecentValue();
		assertStatistics(expected, actual);
		actual.setWindowSize(2);
		expected.setWindowSize(2);
		assertStatistics(expected, actual);
		actual.addValue(9);
		expected.addValue(9);
		assertStatistics(expected, actual);
	}

	@Test
	public void statisticsFollowCommonsMathCopyIntoAnExistingInstance() {
		var actual = new TimeSeriesStatistics(List.of(1d, 2d, 3d));
		assertStatistics(new DescriptiveStatistics(new double[] { 1, 2, 3 }), actual);
		var expected = new DescriptiveStatistics(new double[] { 8, 12 });
		DescriptiveStatistics.copy(expected, actual);
		assertStatistics(expected, actual);
	}

	private static void assertStatistics(DescriptiveStatistics expected, TimeSeriesStatistics actual) {
		assertEquals(expected.getMean(), actual.getMean(), 0);
		assertEquals(expected.getPercentile(50), actual.getMedian(), 0);
		assertEquals(expected.getN(), actual.getCount());
		assertEquals(expected.getN(), actual.getN());
	}
}
