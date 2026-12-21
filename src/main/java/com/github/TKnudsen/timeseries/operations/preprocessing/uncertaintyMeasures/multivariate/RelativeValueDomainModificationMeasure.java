package com.github.TKnudsen.timeseries.operations.preprocessing.uncertaintyMeasures.multivariate;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.github.TKnudsen.ComplexDataObject.data.uncertainty.Double.IValueUncertainty;
import com.github.TKnudsen.ComplexDataObject.data.uncertainty.Double.ValueUncertainty;
import com.github.TKnudsen.ComplexDataObject.data.uncertainty.distribution.ValueUncertaintyDistribution;
import com.github.TKnudsen.ComplexDataObject.model.tools.MathFunctions;
import com.github.TKnudsen.timeseries.data.multivariate.ITimeSeriesMultivariate;
import com.github.TKnudsen.timeseries.data.uncertainty.ITimeSeriesValueUncertaintyCalculationResult;
import com.github.TKnudsen.timeseries.data.uncertainty.multivariate.TimeSeriesMultivariateValueUncertaintyCalculationResult;
import com.github.TKnudsen.timeseries.data.uncertainty.multivariate.UncertaintyMultivariateTimeSeries;

/**
 * <p>
 * Measures pointwise modification as min(1, abs(processed - original) / abs(original)).
 * Unchanged finite observations score zero. A zero baseline becoming nonzero, or an
 * unavailable comparison, scores one. Scores describe bounded modification magnitude,
 * not a fitted probability or confidence interval. Original timestamps and channel order
 * are preserved, and channels must have matching names in the same order.
 * </p>
 *
 * @author Christian Bors
 * @version 1.08
 * @since 2018
 */
public class RelativeValueDomainModificationMeasure extends TimeSeriesMultivariateUncertaintyMeasure {

	/** Retained for existing configurations; exact pointwise calculation does not sample. */
	private Double samplingRate = 0.4;

	private boolean calculateDistributionUncertainty;

	public RelativeValueDomainModificationMeasure() {
		super();
	}

	/**
	 * Preserves the historical sampling-rate configuration without approximating the result.
	 *
	 * @param samplingRate legacy rate in (0, 1]; all valid rates now produce the same exact scores
	 * @throws IllegalArgumentException if the rate is null, non-finite, or outside (0, 1]
	 */
	public RelativeValueDomainModificationMeasure(Double samplingRate) {
		requireValidSamplingRate(samplingRate);
		this.samplingRate = samplingRate;
	}

	/**
	 * @param calculateDistributionUncertainty whether each local score is represented by a
	 *        one-value distribution with identical amount, bounds and quantiles, and zero variance
	 */
	public RelativeValueDomainModificationMeasure(boolean calculateDistributionUncertainty) {
		this.calculateDistributionUncertainty = calculateDistributionUncertainty;
	}

	@Override
	public String getName() {
		return "RelativeValueDomainModificationMeasure";
	}

	@Override
	public String getDescription() {
		return "Bounded pointwise modification magnitude in [0, 1]; unavailable comparisons score 1";
	}

	/**
	 * Compares exact matching timestamps without interpolation. Missing timestamps, nulls,
	 * non-finite values and each input channel's configured missing sentinel score one,
	 * including when both values are missing. Extra processed timestamps are ignored.
	 *
	 * @param originalTimeSeries original observations defining the output timestamps and channels
	 * @param processedTimeSeries processed observations with the same channel names and order
	 * @return relative, bounded modification scores; also stored as the most recent result
	 * @throws IllegalArgumentException if either input is null or their channels are incompatible
	 */
	@Override
	public ITimeSeriesValueUncertaintyCalculationResult<List<IValueUncertainty>> compute(
			ITimeSeriesMultivariate originalTimeSeries, ITimeSeriesMultivariate processedTimeSeries) {
		requireValidSamplingRate(samplingRate);
		if (originalTimeSeries == null || processedTimeSeries == null)
			throw new IllegalArgumentException("Original and processed time series must not be null.");
		int dimensions = originalTimeSeries.getDimensionality();
		if (dimensions != processedTimeSeries.getDimensionality())
			throw new IllegalArgumentException("Original and processed time series must have matching dimensionality.");
		for (int i = 0; i < dimensions; i++) {
			if (originalTimeSeries.getTimeSeries(i) == null || processedTimeSeries.getTimeSeries(i) == null
					|| !Objects.equals(originalTimeSeries.getAttributeName(i), processedTimeSeries.getAttributeName(i)))
				throw new IllegalArgumentException("Original and processed channel names and order must match: channel " + i);
		}

		List<Long> timeStamps = dimensions == 0 ? new ArrayList<>()
				: new ArrayList<>(originalTimeSeries.getTimestamps());
		List<List<IValueUncertainty>> uncertainties = new ArrayList<>(timeStamps.size());
		for (long timeStamp : timeStamps) {
			List<IValueUncertainty> row = new ArrayList<>(dimensions);
			for (int i = 0; i < dimensions; i++) {
				var original = originalTimeSeries.getTimeSeries(i);
				var processed = processedTimeSeries.getTimeSeries(i);
				double score = 1;
				if (original.containsTimestamp(timeStamp) && processed.containsTimestamp(timeStamp)) {
					Double originalValue = original.getValue(timeStamp, false);
					Double processedValue = processed.getValue(timeStamp, false);
					if (isObserved(originalValue, original.getMissingValueIndicator())
							&& isObserved(processedValue, processed.getMissingValueIndicator()))
						score = modificationScore(originalValue, processedValue);
				}
				row.add(calculateDistributionUncertainty ? new ValueUncertaintyDistribution(List.of(score))
						: new ValueUncertainty(score));
			}
			uncertainties.add(row);
		}
		timeSeriesValueUncertainty = new TimeSeriesMultivariateValueUncertaintyCalculationResult(
				new UncertaintyMultivariateTimeSeries(timeStamps, uncertainties), true);
		return timeSeriesValueUncertainty;
	}

	private static boolean isObserved(Double value, Double missingValueIndicator) {
		return value != null && Double.isFinite(value)
				&& (missingValueIndicator == null || !MathFunctions.compareDoubles(value, missingValueIndicator));
	}

	private static double modificationScore(double original, double processed) {
		if (original == processed)
			return 0;
		if (original == 0)
			return 1;
		// A finite-input subtraction overflow implies a change beyond the saturation threshold.
		return Math.min(1, Math.abs(processed - original) / Math.abs(original));
	}

	private static void requireValidSamplingRate(Double samplingRate) {
		if (samplingRate == null || !Double.isFinite(samplingRate) || samplingRate <= 0 || samplingRate > 1)
			throw new IllegalArgumentException("Sampling rate must be finite and in (0, 1].");
	}

	public boolean isCalculateDistributionUncertainty() {
		return calculateDistributionUncertainty;
	}

	/**
	 * Selects the representation without changing the local scores. Distribution mode represents
	 * each score as a one-value distribution, not as a population of changes at other timestamps.
	 *
	 * @param calculateDistributionUncertainty whether to return one-value distributions
	 */
	public void setCalculateDistributionUncertainty(boolean calculateDistributionUncertainty) {
		this.calculateDistributionUncertainty = calculateDistributionUncertainty;
	}
}
