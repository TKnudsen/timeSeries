package com.github.TKnudsen.timeseries.operations.transformations.descriptors.univariate;

import java.util.ArrayList;
import java.util.List;

import com.github.TKnudsen.ComplexDataObject.data.features.numericalData.NumericalFeature;
import com.github.TKnudsen.ComplexDataObject.data.features.numericalData.NumericalFeatureVector;
import com.github.TKnudsen.ComplexDataObject.data.time.TimeDuration;
import com.github.TKnudsen.ComplexDataObject.data.time.TimeQuantization;
import com.github.TKnudsen.ComplexDataObject.model.processors.ParameterSupportTools;
import com.github.TKnudsen.ComplexDataObject.model.processors.complexDataObject.DataTransformationCategory;
import com.github.TKnudsen.ComplexDataObject.model.transformations.descriptors.IDescriptor;
import com.github.TKnudsen.ComplexDataObject.model.transformations.descriptors.numericalFeatures.INumericFeatureVectorDescriptor;
import com.github.TKnudsen.timeseries.data.univariate.ITimeSeriesUnivariate;
import com.github.TKnudsen.timeseries.data.univariate.TimeSeriesUnivariate;
import com.github.TKnudsen.timeseries.operations.tools.TimeDurationTools;
import com.github.TKnudsen.timeseries.operations.tools.TimeSeriesTools;
import com.github.TKnudsen.timeseries.operations.transformations.descriptors.ITimeSeriesDescriptorInverseFunction;

/**
 * <p>
 * Title: PiecewiseAggregateApproximationDescriptor
 * </p>
 * 
 * <p>
 * Description: Piecewise Aggregate Approximation (PAA) was proposed by Keogh et
 * al. in the following publication:
 * 
 * Keogh, E,. Chakrabarti, K,. Pazzani, M. and Mehrotra.: Dimensionality Reduction
 * for Fast Similarity Search in Large Time Series Databases. Journal of
 * Knowledge and Information Systems, 2000.
 * 
 * The algorithm aggregates the values of a time series according to a constant
 * time interval (here: quantization). Thus, the algorithm is sensitive to the
 * value domain, but not to the temporal domain.
 * </p>
 * 
 * <p>
 * Copyright: Copyright (c) 2016-2018
 * </p>
 * 
 * @author Juergen Bernard
 * @version 1.05
 */
public class PiecewiseAggregateApproximationDescriptor
		implements INumericFeatureVectorDescriptor<ITimeSeriesUnivariate>, ITimeSeriesDescriptorInverseFunction {

	private TimeDuration quantization;

	/**
	 * for serialization purposes
	 */
	private PiecewiseAggregateApproximationDescriptor() {
		this.quantization = new TimeDuration(TimeQuantization.DAYS, 10);
	}

	public PiecewiseAggregateApproximationDescriptor(TimeDuration quantization) {
		TimeDurationTools.requirePositiveDuration(quantization);
		this.quantization = quantization;
	}

	@Override
	public List<NumericalFeatureVector> transform(ITimeSeriesUnivariate input) {
		List<NumericalFeatureVector> featureVectors = new ArrayList<>();

		long interval = TimeDurationTools.requirePositiveDuration(quantization);
		List<NumericalFeature> features = new ArrayList<>();
		long start = input.getFirstTimestamp();
		long last = input.getLastTimestamp();
		int index = 1;
		while (start < last) {
			if (start > Long.MAX_VALUE - interval)
				break;
			long end = start + interval;
			if (end > last)
				break;
			features.add(new NumericalFeature("Aggregate " + index++,
					TimeSeriesTools.getValueFromInterval(input, start, end)));
			start = end;
		}

		NumericalFeatureVector featureVector = new NumericalFeatureVector(features);
		featureVector.setMaster(input);
		featureVector.add("Descriptor", getName());
		if (input.getName() != null)
			featureVector.setName(input.getName());

		featureVectors.add(featureVector);
		return featureVectors;
	}

	@Override
	public List<NumericalFeatureVector> transform(List<ITimeSeriesUnivariate> inputObjects) {
		List<NumericalFeatureVector> featureVectors = new ArrayList<>();

		for (ITimeSeriesUnivariate timeSeries : inputObjects)
			featureVectors.addAll(transform(timeSeries));

		return featureVectors;
	}

	@Override
	public String getName() {
		return "Piecewise Aggregate Approximation Descriptor, quantization = " + quantization;
	}

	@Override
	public String getDescription() {
		return getName()
				+ ", calculates piecewise aggregates of a given time series and transforms these values to a NumericalFeatureVector.";
	}

	public TimeDuration getQuantization() {
		return quantization;
	}

	public void setQuantization(TimeDuration quantization) {
		TimeDurationTools.requirePositiveDuration(quantization);
		this.quantization = quantization;
	}

	@Override
	public List<IDescriptor<ITimeSeriesUnivariate, NumericalFeatureVector>> getAlternativeParameterizations(int count) {
		List<Long> longs = ParameterSupportTools.getAlternativeLongs(quantization.getDuration(), count);

		List<IDescriptor<ITimeSeriesUnivariate, NumericalFeatureVector>> processors = new ArrayList<>();
		for (Long l : longs)
			processors.add(new PiecewiseAggregateApproximationDescriptor(new TimeDuration(quantization.getType(), l)));

		return processors;
	}

	@Override
	/**
	 * inverts a NumericalFeatureVector w.r.t. the PAA aggregation theme. Problem:
	 * averages of every Feature represent a duration, not a concrete time stamp
	 * (Gartenzaunproblem). Time series must be created by extra/interpolation
	 * between adjacent feature values.
	 * 
	 */
	public ITimeSeriesUnivariate invertFunction(NumericalFeatureVector featureVector) {
		if (featureVector == null)
			return null;

		// start
		Long start = 0L;
		if (featureVector.getAttribute("FirstTimestamp") != null)
			try {
				start = (Long) featureVector.getAttribute("FirstTimestamp");
			} catch (Exception e) {

			}

		// end
		Long end = 0L;
		if (featureVector.getAttribute("LastTimestamp") != null)
			try {
				end = (Long) featureVector.getAttribute("LastTimestamp");
			} catch (Exception e) {

			}

		double[] vector = featureVector.getVector();
		if (vector == null)
			return null;

		List<Long> timeStamps = new ArrayList<>();
		List<Double> values = new ArrayList<>();

		// start
		timeStamps.add(start);
		values.add(vector[0]);

		// intermediates
		double scale = (end - start) / (double) (vector.length - 1);
		for (int i = 1; i < vector.length - 1; i++) {
			timeStamps.add((long) (start + i * scale));
			// interpolate between latter and current
			values.add((vector[i] + vector[i - 1]) * 0.5);
		}
		// end
		timeStamps.add(end);
		values.add(vector[vector.length - 1]);

		return new TimeSeriesUnivariate(timeStamps, values);
	}

	@Override
	public DataTransformationCategory getDataTransformationCategory() {
		return DataTransformationCategory.DESCRIPTOR;
	}

	@Override
	public boolean equals(Object o) {
		if (o == this)
			return true;
		if (!(o instanceof PiecewiseAggregateApproximationDescriptor))
			return false;

		PiecewiseAggregateApproximationDescriptor other = (PiecewiseAggregateApproximationDescriptor) o;

		return other.quantization.equals(quantization);
	}

}
