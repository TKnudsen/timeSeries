package com.github.TKnudsen.timeseries.operations.transformations.descriptors.univariate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.apache.commons.math3.complex.Complex;
import org.apache.commons.math3.transform.DftNormalization;
import org.apache.commons.math3.transform.FastFourierTransformer;
import org.apache.commons.math3.transform.TransformType;

import com.github.TKnudsen.ComplexDataObject.data.features.numericalData.NumericalFeature;
import com.github.TKnudsen.ComplexDataObject.data.features.numericalData.NumericalFeatureVector;
import com.github.TKnudsen.ComplexDataObject.model.processors.ParameterSupportTools;
import com.github.TKnudsen.ComplexDataObject.model.processors.complexDataObject.DataTransformationCategory;
import com.github.TKnudsen.ComplexDataObject.model.tools.MathFunctions;
import com.github.TKnudsen.ComplexDataObject.model.transformations.descriptors.IDescriptor;
import com.github.TKnudsen.ComplexDataObject.model.transformations.descriptors.numericalFeatures.INumericFeatureVectorDescriptor;
import com.github.TKnudsen.timeseries.data.univariate.ITimeSeriesUnivariate;
import com.github.TKnudsen.timeseries.data.univariate.TimeSeriesUnivariate;
import com.github.TKnudsen.timeseries.operations.tools.TimeSeriesTools;

/**
 * <p>
 * Describes equidistant real-valued time series using unitary discrete Fourier coefficients.
 * Retains a frequency prefix and can reconstruct the last successfully transformed signal,
 * restoring omitted conjugate frequencies. Feature flags affect output features only.
 * </p>
 *
 * @version 1.05
 * @since 2017
 */
public class FourierTransformDescriptor implements INumericFeatureVectorDescriptor<ITimeSeriesUnivariate> {

	// parameters
	private int coefficientCount;

	private boolean useRealFeatures = false;

	private boolean useImaginaryFeatures = true;

	/** Retained real and imaginary coefficients of the last successful transform. */
	Double[][] complex;

	private int sampleCount;

	@SuppressWarnings("unused")
	private FourierTransformDescriptor() {
		this(3);
	}

	public FourierTransformDescriptor(int coefficientCount) {
		if (coefficientCount < 2)
			throw new IllegalArgumentException("FourierTransformDescriptor: coefficient needs to be at least 2");

		this.coefficientCount = coefficientCount;
	}

	@Override
	public List<IDescriptor<ITimeSeriesUnivariate, NumericalFeatureVector>> getAlternativeParameterizations(int count) {
		List<Integer> integers = ParameterSupportTools.getAlternativeIntegers(coefficientCount, count);

		List<IDescriptor<ITimeSeriesUnivariate, NumericalFeatureVector>> descriptors = new ArrayList<>();
		for (Integer i : integers) {
			if (i < 2)
				continue;
			FourierTransformDescriptor descriptor = new FourierTransformDescriptor(i);
			descriptor.setUseRealFeatures(useRealFeatures);
			descriptor.setUseImaginaryFeatures(useImaginaryFeatures);
			descriptors.add(descriptor);
		}

		return descriptors;
	}

	/**
	 * Computes a prefix of the unitary DFT without padding or changing the input.
	 *
	 * @param timeSeries equidistant signal, or null
	 * @return one feature vector, or null for null input
	 * @throws IllegalArgumentException if fewer than two samples exist, coefficients exceed samples,
	 *         timestamps are irregular, or any observation is missing or non-finite
	 */
	@Override
	public List<NumericalFeatureVector> transform(ITimeSeriesUnivariate timeSeries) {
		if (timeSeries == null)
			return null;

		List<Double> values = timeSeries.getValues();
		int size = values.size();
		if (size < 2 || coefficientCount > size)
			throw new IllegalArgumentException(getName() + " requires at least as many samples as coefficients.");
		if (!TimeSeriesTools.isEquidistant(timeSeries))
			throw new IllegalArgumentException(getName() + " requires an equidistant time series.");
		long interval;
		try {
			interval = Math.subtractExact(timeSeries.getTimestamp(1), timeSeries.getTimestamp(0));
		} catch (ArithmeticException e) {
			throw new IllegalArgumentException("Sampling interval exceeds the timestamp range.", e);
		}
		if (interval <= 0)
			throw new IllegalArgumentException("Sampling interval must be positive.");

		Complex[] signal = new Complex[size];
		Double missing = timeSeries.getMissingValueIndicator();
		for (int i = 0; i < size; i++) {
			Double value = values.get(i);
			if (value == null || !Double.isFinite(value)
					|| (missing != null && MathFunctions.compareDoubles(value, missing)))
				throw new IllegalArgumentException("Fourier observations must be finite and non-missing: sample " + i);
			signal[i] = new Complex(value, 0);
		}
		Complex[] coefficients = transformComplex(signal, coefficientCount, TransformType.FORWARD);
		Double[][] retained = new Double[coefficientCount][2];
		List<NumericalFeature> features = new ArrayList<>();
		for (int i = 0; i < coefficientCount; i++) {
			retained[i][0] = coefficients[i].getReal();
			retained[i][1] = coefficients[i].getImaginary();
			if (useRealFeatures)
				features.add(new NumericalFeature("FT coefficient " + (i + 1) + " (real)", retained[i][0]));
			if (useImaginaryFeatures)
				features.add(new NumericalFeature("FT coefficient " + (i + 1) + " (imaginary)", retained[i][1]));
		}
		NumericalFeatureVector fv = new NumericalFeatureVector(features);
		fv.add("FourierConvention", "UNITARY_DFT_V1");
		fv.add("SampleCount", size);
		fv.add("SamplingInterval", interval);
		complex = retained;
		sampleCount = size;
		return Arrays.asList(fv);
	}

	/** Uses the existing FFT for power-of-two lengths and a direct DFT otherwise. */
	private static Complex[] transformComplex(Complex[] signal, int outputCount, TransformType direction) {
		int size = signal.length;
		if ((size & (size - 1)) == 0)
			return new FastFourierTransformer(DftNormalization.UNITARY).transform(signal, direction);

		Complex[] result = new Complex[outputCount];
		double sign = direction == TransformType.FORWARD ? -1 : 1;
		double normalization = Math.sqrt(size);
		for (int k = 0; k < outputCount; k++) {
			double real = 0;
			double imaginary = 0;
			for (int i = 0; i < size; i++) {
				double angle = sign * 2 * Math.PI * k * i / size;
				double cosine = Math.cos(angle);
				double sine = Math.sin(angle);
				real += signal[i].getReal() * cosine - signal[i].getImaginary() * sine;
				imaginary += signal[i].getReal() * sine + signal[i].getImaginary() * cosine;
			}
			result[k] = new Complex(real / normalization, imaginary / normalization);
		}
		return result;
	}

	@Override
	public List<NumericalFeatureVector> transform(List<ITimeSeriesUnivariate> timeSeriesList) {
		if (timeSeriesList == null)
			return null;

		List<NumericalFeatureVector> fvs = new ArrayList<>();

		for (ITimeSeriesUnivariate timeSeries : timeSeriesList)
			fvs.addAll(transform(timeSeries));

		return fvs;
	}

	/**
	 * Reconstructs the last successfully transformed signal using both cached components,
	 * independently of the feature flags. Missing conjugate frequencies are restored once;
	 * unretained frequency pairs remain zero. DC and Nyquist are not doubled.
	 *
	 * @param quantization positive spacing of output timestamps, starting at zero
	 * @param size original sample count; different-length resynthesis is not supported
	 * @return reconstructed series, or null if no signal has been transformed
	 * @throws IllegalArgumentException if size differs, spacing is non-positive, or timestamps overflow
	 */
	public ITimeSeriesUnivariate invertFT(long quantization, int size) {
		if (complex == null)
			return null;
		if (size != sampleCount)
			throw new IllegalArgumentException("Inverse Fourier transform requires the original sample count.");
		if (quantization <= 0)
			throw new IllegalArgumentException("Inverse Fourier timestamp spacing must be positive.");
		try {
			Math.multiplyExact((long) size - 1, quantization);
		} catch (ArithmeticException e) {
			throw new IllegalArgumentException("Inverse Fourier timestamps exceed the timestamp range.", e);
		}

		Complex[] spectrum = new Complex[size];
		Arrays.fill(spectrum, Complex.ZERO);
		for (int k = 0; k < complex.length; k++)
			spectrum[k] = new Complex(complex[k][0], complex[k][1]);
		for (int k = 1; k < complex.length; k++) {
			int mirror = size - k;
			if (mirror >= complex.length)
				spectrum[mirror] = spectrum[k].conjugate();
		}
		Complex[] reconstructed = transformComplex(spectrum, size, TransformType.INVERSE);
		List<Long> timeStamps = new ArrayList<>();
		List<Double> invertedValues = new ArrayList<>();
		for (int i = 0; i < size; i++) {
			timeStamps.add(i * quantization);
			invertedValues.add(reconstructed[i].getReal());
		}
		return new TimeSeriesUnivariate(timeStamps, invertedValues);
	}

	@Override
	public DataTransformationCategory getDataTransformationCategory() {
		return DataTransformationCategory.DESCRIPTOR;
	}

	@Override
	public String getName() {
		return "Fourier Transform Descriptor";
	}

	@Override
	public String getDescription() {
		return "Unitary discrete Fourier coefficients of equidistant time series";
	}

	public int getCoefficientCount() {
		return coefficientCount;
	}

	public void setCoefficientCount(int coefficientCount) {
		if (coefficientCount < 2)
			throw new IllegalArgumentException("FourierTransformDescriptor: coefficient needs to be at least 2");
		this.coefficientCount = coefficientCount;
	}

	public boolean isUseRealFeatures() {
		return useRealFeatures;
	}

	public void setUseRealFeatures(boolean useRealFeatures) {
		this.useRealFeatures = useRealFeatures;
	}

	public boolean isUseImaginaryFeatures() {
		return useImaginaryFeatures;
	}

	public void setUseImaginaryFeatures(boolean useImaginaryFeatures) {
		this.useImaginaryFeatures = useImaginaryFeatures;
	}

	@Override
	public boolean equals(Object o) {
		if (o == this)
			return true;
		if (!(o instanceof FourierTransformDescriptor))
			return false;

		FourierTransformDescriptor other = (FourierTransformDescriptor) o;

		if (coefficientCount != other.coefficientCount)
			return false;
		if (useRealFeatures != other.useRealFeatures)
			return false;
		if (useImaginaryFeatures != other.useImaginaryFeatures)
			return false;

		return true;
	}
}
