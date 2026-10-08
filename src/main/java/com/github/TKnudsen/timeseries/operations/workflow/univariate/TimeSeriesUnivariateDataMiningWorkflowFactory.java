package com.github.TKnudsen.timeseries.operations.workflow.univariate;

import java.util.List;

import com.github.TKnudsen.ComplexDataObject.data.enums.NormalizationType;
import com.github.TKnudsen.ComplexDataObject.data.features.numericalData.NumericalFeatureVector;
import com.github.TKnudsen.ComplexDataObject.model.distanceMeasure.IDistanceMeasure;
import com.github.TKnudsen.ComplexDataObject.model.processors.features.numericalData.INumericalFeatureVectorProcessor;
import com.github.TKnudsen.ComplexDataObject.model.processors.features.numericalData.NormalizationRoutineFactory;
import com.github.TKnudsen.ComplexDataObject.model.transformations.descriptors.numericalFeatures.INumericFeatureVectorDescriptor;
import com.github.TKnudsen.timeseries.data.univariate.ITimeSeriesUnivariate;
import com.github.TKnudsen.timeseries.operations.preprocessing.ITimeSeriesPreprocessor;

/**
 * <p>
 * Assembles a {@link TimeSeriesUnivariateDataMiningWorkflow} pipeline from its parts
 * (preprocessing routines, descriptor, feature vector normalization, distance
 * measure) in the fixed order the pipeline runs them.
 * </p>
 *
 * @version 1.04
 * @since 2017
 */
public class TimeSeriesUnivariateDataMiningWorkflowFactory {

	public static TimeSeriesUnivariateDataMiningWorkflow createWorkflow(
			List<ITimeSeriesPreprocessor<ITimeSeriesUnivariate>> preprocessingRoutines,
			INumericFeatureVectorDescriptor<ITimeSeriesUnivariate> descriptor, NormalizationType normalizationType,
			IDistanceMeasure<NumericalFeatureVector> distanceMeasure) {

		TimeSeriesUnivariateDataMiningWorkflow workflow = new TimeSeriesUnivariateDataMiningWorkflow();

		for (ITimeSeriesPreprocessor<ITimeSeriesUnivariate> processor : preprocessingRoutines)
			workflow.addPreProcessor(processor);

		workflow.setDescriptor(descriptor);

		INumericalFeatureVectorProcessor normalizationRoutine = NormalizationRoutineFactory
				.createNormalizationRoutine(normalizationType);
		workflow.addFeatureProcessor(normalizationRoutine);

		workflow.setDistanceMeasure(distanceMeasure);

		return workflow;

	}
}
