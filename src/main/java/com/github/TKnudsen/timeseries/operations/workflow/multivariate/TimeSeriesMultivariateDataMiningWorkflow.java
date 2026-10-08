package com.github.TKnudsen.timeseries.operations.workflow.multivariate;

import java.util.ArrayList;
import java.util.List;

import com.github.TKnudsen.ComplexDataObject.data.features.numericalData.NumericalFeatureVector;
import com.github.TKnudsen.ComplexDataObject.model.distanceMeasure.IDistanceMeasure;
import com.github.TKnudsen.ComplexDataObject.model.distanceMeasure.featureVector.EuclideanDistanceMeasure;
import com.github.TKnudsen.ComplexDataObject.model.processors.IDataProcessor;
import com.github.TKnudsen.ComplexDataObject.model.transformations.descriptors.IDescriptor;
import com.github.TKnudsen.timeseries.data.multivariate.ITimeSeriesMultivariate;
import com.github.TKnudsen.timeseries.operations.workflow.ITimeSeriesDataMiningWorkflow;

/**
 * <p>
 * General implementation of the data mining pipeline for multivariate time series:
 * runs its pre-processors over the input in a fixed order, extracts feature vectors
 * with its descriptor, then runs its feature processors over the result, also in a
 * fixed order. One pass, no branching, no persisted state across calls -- see
 * {@link com.github.TKnudsen.ComplexDataObject.model.workflow.IDataMiningWorkflow} for
 * why "workflow" does not imply orchestration here.
 * </p>
 *
 * @version 1.07
 * @since 2016
 */
public class TimeSeriesMultivariateDataMiningWorkflow
		implements ITimeSeriesDataMiningWorkflow<ITimeSeriesMultivariate> {

	/**
	 * Routines to be applied on the input multivariate time series. Preprocessing,
	 * etc.
	 */
	List<IDataProcessor<ITimeSeriesMultivariate>> dataProcessors = new ArrayList<>();

	/**
	 * Transformation of the multivariate time series into the feature space
	 */
	IDescriptor<ITimeSeriesMultivariate, NumericalFeatureVector> descriptor = null;

	/**
	 * Feature vector representation of the multivariate time series. Output of the
	 * descriptor.
	 */
	private List<NumericalFeatureVector> featureVectors;

	/**
	 * Routines to be applied on the feature vectors. Normalizations, etc.
	 */
	List<IDataProcessor<NumericalFeatureVector>> featureVectorProcessors = new ArrayList<>();

	/**
	 * Distance measure for the resulting feature vectors.
	 */
	IDistanceMeasure<NumericalFeatureVector> distanceMeasure = new EuclideanDistanceMeasure();

	@Override
	public void addPreProcessor(IDataProcessor<ITimeSeriesMultivariate> processor) {
		addPreProcessor(processor, false);
	}

	@Override
	public void addPreProcessor(IDataProcessor<ITimeSeriesMultivariate> processor, boolean firstPosition) {
		if (firstPosition)
			dataProcessors.add(0, processor);
		else
			dataProcessors.add(processor);
	}

	@Override
	public IDistanceMeasure<NumericalFeatureVector> getDistanceMeasure() {
		return distanceMeasure;
	}

	@Override
	public void setDistanceMeasure(IDistanceMeasure<NumericalFeatureVector> distanceMeasure) {
		this.distanceMeasure = distanceMeasure;
	}

	@Override
	public void addFeatureProcessor(IDataProcessor<NumericalFeatureVector> featureProcessor) {
		this.featureVectorProcessors.add(featureProcessor);
	}

	@Override
	public List<NumericalFeatureVector> apply(List<ITimeSeriesMultivariate> data) {
		for (IDataProcessor<ITimeSeriesMultivariate> p : dataProcessors)
			p.process(data);

		if (descriptor != null)
			featureVectors = descriptor.transform(data);

		if (featureVectorProcessors != null && featureVectors != null)
			for (IDataProcessor<NumericalFeatureVector> fvProcessor : featureVectorProcessors)
				if (fvProcessor != null)
					fvProcessor.process(featureVectors);

		return featureVectors;
	}

	@Override
	public void setDescriptor(IDescriptor<ITimeSeriesMultivariate, NumericalFeatureVector> descriptor) {
		this.descriptor = descriptor;
	}
}
