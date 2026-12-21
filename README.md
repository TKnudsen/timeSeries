# timeSeries

A Java library of data structures and algorithms for time series data, building
on [ComplexDataObject](https://github.com/TKnudsen/ComplexDataObject).

It provides univariate and multivariate time series types and a broad set of
operations: preprocessing, transformations and descriptors, distance measures,
segmentation, prediction, degree-of-interest scoring, and JSON/WEKA I/O.

## Data model

```text
com.github.TKnudsen.timeseries.data
├── univariate      ITimeSeriesUnivariate, TimeSeriesUnivariate, factories,
│                   labeled and symbolic variants, TimeValuePairUnivariate
├── multivariate    ITimeSeriesMultivariate, TimeSeriesMultivariate, labeled
│                   variants (incl. events/intervals/durations)
├── primitives      shared time/value primitives
├── uncertainty     time series with per-observation uncertainty
└── dataGeneration  synthetic time series generators
```

A time series is an ordered sequence of `(timestamp, value)` observations.
Univariate values are `Double`; multivariate values are numeric vectors. Missing
observations are represented explicitly through a missing-value indicator rather
than being dropped silently.

## Operations

```text
com.github.TKnudsen.timeseries.operations
├── preprocessing    univariate and multivariate cleaning: linear interpolation,
│                    equidistance, temporal quantization, smoothing,
│                    missing-value handling, uncertainty measures
├── transformations  descriptors (e.g. Piecewise Aggregate Approximation,
│                    Perceptually Important Points) and feature extraction
├── distance         distance measures for time series and extracted features
├── segmentation     splitting series into segments
├── prediction       forecasting operations
├── degreeOfInterest interestingness scoring of time series
├── tools            TimeSeriesTools, TimeDurationTools and related helpers
├── io               JSON (Jackson) load/save and a WEKA converter
└── workflow         composable data-processing pipelines
```

## Usage

```java
import com.github.TKnudsen.timeseries.data.univariate.ITimeSeriesUnivariate;
import com.github.TKnudsen.timeseries.data.univariate.TimeSeriesUnivariateFactory;
import com.github.TKnudsen.timeseries.operations.io.json.timeSeries.JSONTimeSeriesWriter;
import com.github.TKnudsen.timeseries.operations.io.json.timeSeries.JSONTimeSeriesLoader;

List<Long> timeStamps = List.of(0L, 1000L, 2000L, 3000L);
List<Double> values = List.of(1.0, 3.0, 2.0, 4.0);

ITimeSeriesUnivariate ts = TimeSeriesUnivariateFactory.newTimeSeries(timeStamps, values);

JSONTimeSeriesWriter.writeToFile(ts, "series.json");
ITimeSeriesUnivariate loaded = JSONTimeSeriesLoader.loadFromFile("series.json");
```

## Build

```bash
mvn clean install
```

Requires Java 21. Depends on ComplexDataObject and DMandML (both on Maven
Central), Jackson, de.javagl nd-tuples / nd-distance, and Apache Commons.

## License

Apache License 2.0. See `LICENSE`.
