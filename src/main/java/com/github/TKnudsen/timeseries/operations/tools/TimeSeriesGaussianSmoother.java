package com.github.TKnudsen.timeseries.operations.tools;

import java.util.ArrayList;
import java.util.List;

import com.github.TKnudsen.ComplexDataObject.model.tools.MathFunctions;
import com.github.TKnudsen.DMandML.model.tools.density.GaussianKernelSmoother;
import com.github.TKnudsen.timeseries.data.univariate.ITimeSeriesUnivariate;
import com.github.TKnudsen.timeseries.data.univariate.TimeSeriesUnivariate;

/**
 * Smooths a time series via Gaussian kernel regression ({@link
 * GaussianKernelSmoother}): every output value is a Gaussian-weighted
 * average of the input series' values, weighted by time-distance to that
 * output's timestamp. The bandwidth is in the series' own timestamp units
 * (typically milliseconds).
 *
 * @since 2026
 */
public class TimeSeriesGaussianSmoother {

	private final GaussianKernelSmoother smoother;

	public TimeSeriesGaussianSmoother(double bandwidth) {
		this.smoother = new GaussianKernelSmoother(bandwidth);
	}

	/** Smooths at the same timestamps as the input series. */
	public ITimeSeriesUnivariate smooth(ITimeSeriesUnivariate timeSeries) {
		return smooth(timeSeries, timeSeries.getTimestamps());
	}

	/**
	 * Smooths at the requested timestamps, excluding null, non-finite and configured
	 * missing values with their timestamps. If no usable observations remain, each
	 * requested timestamp receives NaN.
	 *
	 * @param timeSeries source observations
	 * @param evaluationTimestamps ordered timestamps at which to evaluate the smoother
	 * @return smoothed values at the requested timestamps
	 */
	public ITimeSeriesUnivariate smooth(ITimeSeriesUnivariate timeSeries, List<Long> evaluationTimestamps) {
		List<Double> x = new ArrayList<>();
		List<Double> y = new ArrayList<>();
		Double missing = timeSeries.getMissingValueIndicator();
		for (int i = 0; i < timeSeries.size(); i++) {
			Double value = timeSeries.getValue(i);
			if (value == null || !Double.isFinite(value)
					|| (missing != null && MathFunctions.compareDoubles(value, missing)))
				continue;
			x.add((double) timeSeries.getTimestamp(i));
			y.add(value);
		}

		List<Double> evaluationPoints = new ArrayList<>();
		for (Long timestamp : evaluationTimestamps)
			evaluationPoints.add(timestamp.doubleValue());

		List<Double> smoothedValues = smoother.smooth(x, y, evaluationPoints);

		return new TimeSeriesUnivariate(evaluationTimestamps, smoothedValues);
	}

	public double getBandwidth() {
		return smoother.getBandwidth();
	}

	public void setBandwidth(double bandwidth) {
		smoother.setBandwidth(bandwidth);
	}

}
