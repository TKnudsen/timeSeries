# timeSeries

A Java library of data structures and algorithms for time series data, building
on [ComplexDataObject](https://github.com/TKnudsen/ComplexDataObject).

It provides univariate and multivariate time series types and a broad set of
operations: preprocessing, transformations and descriptors, distance measures,
segmentation, prediction, degree-of-interest scoring, and JSON/WEKA I/O.

## Installation

Requires Java 21 or newer. Add the following dependency to your Maven project's
`pom.xml`:

```xml
<dependency>
    <groupId>com.github.tknudsen</groupId>
    <artifactId>time-series</artifactId>
    <version>0.1.0</version>
</dependency>
```

Maven resolves transitive dependencies automatically. To use a checkout before
its version is published to Maven Central, install it into your local Maven
repository using the build instructions below.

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

Clone and install the library into your local Maven repository:

```bash
git clone https://github.com/TKnudsen/timeSeries.git
cd timeSeries
mvn clean install
```

If you already have a checkout, run `mvn clean install` from its root directory.

Requires Java 21. Depends on ComplexDataObject and DMandML (both on Maven
Central), Jackson, de.javagl nd-tuples / nd-distance, and Apache Commons.

## Citation

If you use timeSeries in research, please cite the software version you used.
Machine-readable author and version metadata is maintained in
[CITATION.cff](CITATION.cff).

For version 0.1.0:

> Juergen Bernard, Christian Ritter, Christian Bors, David Sessler, Heiko Reinemuth,
> and Cristian Blaga. *timeSeries: A Java Library for Time Series Data and Processing*.
> Version 0.1.0. [Source repository](https://github.com/TKnudsen/timeSeries).

## License

Apache License 2.0. See `LICENSE`.
