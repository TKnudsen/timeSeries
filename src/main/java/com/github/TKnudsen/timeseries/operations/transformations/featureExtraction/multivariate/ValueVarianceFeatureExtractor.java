package com.github.TKnudsen.timeseries.operations.transformations.featureExtraction.multivariate;

/**
 * Extracts a feature for every multivariate time series based on the variance information of individual
 * dimensions.
 *
 * @author Juergen Bernard
 * @version 1.01
 * @since 2017
 */
public class ValueVarianceFeatureExtractor extends DimensionBasedTimeSeriesMultivariateFeatureExtractor {

	@Override
	protected void initializeUnivariateTimeSeriesFeatureExtractor() {
		setUnivariateTimeSeriesFeatureExtractor(new com.github.TKnudsen.timeseries.operations.transformations.featureExtraction.ValueVarianceFeatureExtractor());
	}

	@Override
	public String getName() {
		return "Variance";
	}

}
