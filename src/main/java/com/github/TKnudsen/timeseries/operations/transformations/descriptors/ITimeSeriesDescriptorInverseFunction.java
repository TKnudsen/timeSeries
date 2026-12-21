package com.github.TKnudsen.timeseries.operations.transformations.descriptors;

import com.github.TKnudsen.ComplexDataObject.data.features.numericalData.NumericalFeatureVector;
import com.github.TKnudsen.timeseries.data.univariate.ITimeSeriesUnivariate;

/**
 * inverts the function f(TS) to FV as good as possible. Useful to assess the accuracy of descriptors visually.
 *
 * @author Juergen Bernard
 * @version 1.02
 * @since 2017
 */
public interface ITimeSeriesDescriptorInverseFunction {

	public ITimeSeriesUnivariate invertFunction(NumericalFeatureVector featureVector);
}