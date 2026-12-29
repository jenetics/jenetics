/*
 * Java Genetic Algorithm Library (@__identifier__@).
 * Copyright (c) @__year__@ Franz Wilhelmstötter
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * Author:
 *    Franz Wilhelmstötter (franz.wilhelmstoetter@gmail.com)
 */
package io.jenetics.stat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static io.jenetics.distassert.assertion.Assertions.assertThat;

import java.util.Random;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.jenetics.distassert.assertion.PearsonsChiSquared;
import io.jenetics.distassert.distribution.LinearDistribution;
import io.jenetics.distassert.distribution.TriangularDistribution;
import io.jenetics.distassert.observation.Histogram;
import io.jenetics.distassert.observation.Interval;
import io.jenetics.distassert.observation.Observer;
import io.jenetics.distassert.observation.Sample;
import io.jenetics.util.DoubleRange;
import io.jenetics.util.IntRange;
import io.jenetics.util.RandomRegistry;
import io.jenetics.util.StableRandomExecutor;

/**
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 */
public class SamplersTest {

	@Test
	public void uniformIntSampleOfNegativeRange() {
		final var random = new Random(123);
		final var range = new IntRange(-3, 3);

		final var samples = IntStream.range(0, 1_000)
			.map(_ -> Sampler.UNIFORM.sample(random, range))
			.boxed()
			.collect(Collectors.toSet());

		assertThat(samples).containsExactlyInAnyOrder(-3, -2, -1, 0, 1, 2);
	}

	@Test
	public void linearMeanOneHalf() {
		final var interval = new Interval(0, 10);
		final var range = new DoubleRange(interval.min(), interval.max());
		final var sampler = Samplers.linear(0.5);

		final var observation = Observer
			.using(new StableRandomExecutor(123))
			.observe(
				consumer -> {
					final var random = RandomRegistry.random();
					for (int i = 0; i < 1_000_000; ++i) {
						consumer.accept(sampler.sample(random, range));
					}
				},
				Histogram.Partition.of(interval, 20)
			);

		assertThat(observation).isUniform();
	}

	@Test
	public void linearMeanSqrtTwoHalf() {
		final var interval = new Interval(0, 10);
		final var range = new DoubleRange(interval.min(), interval.max());
		final var sampler = Samplers.linear(Math.sqrt(2)/2.0);

		final var observation = Observer
			.using(new StableRandomExecutor(123))
			.observe(
				consumer -> {
					final var random = RandomRegistry.random();
					for (int i = 0; i < 1_000_000; ++i) {
						consumer.accept(sampler.sample(random, range));
					}
				},
				Histogram.Partition.of(interval, 20)
			);

		assertThat(observation)
			.follows(new LinearDistribution(interval, 0));
	}

	@Test
	public void linearOneMeanMinusSqrtTwoHalf() {
		final var interval = new Interval(0, 10);
		final var range = new DoubleRange(interval.min(), interval.max());
		final var sampler = Samplers.linear(1 - Math.sqrt(2)/2.0);

		final var observation = Observer
			.using(new StableRandomExecutor(123))
			.observe(
				consumer -> {
					final var random = RandomRegistry.random();
					for (int i = 0; i < 1_000_000; ++i) {
						consumer.accept(sampler.sample(random, range));
					}
				},
				Histogram.Partition.of(interval, 20)
			);

		assertThat(observation)
			.follows(new LinearDistribution(interval, 2.0/interval.size()));
	}

	@Test(dataProvider = "ranges")
	public void linearBoundaryMinValue(final DoubleRange range) {
		final var random = RandomGenerator.getDefault();
		final var sampler = Samplers.linear(0.0);

		assertThat(sampler.sample(random, range))
			.isEqualTo(range.min());
	}

	@Test(dataProvider = "ranges")
	public void linearBoundaryMaxValue(final DoubleRange range) {
		final var random = RandomGenerator.getDefault();
		final var sampler = Samplers.linear(Math.nextDown(1.0));

		assertThat(sampler.sample(random, range))
			.isEqualTo(Math.nextDown(range.max()));
	}

	@Test(dataProvider = "ranges")
	public void linearSamples(final DoubleRange range) {
		final var random = RandomGenerator.getDefault();

		double previous = 0;
		for (int i = 0; i < 100_000; ++i) {
			final var sampler = Samplers.linear(random.nextDouble());
			final var sample = sampler.sample(random, range);

			assertThat(sample).isNotEqualTo(previous);

			assertThat(sample)
				.isGreaterThanOrEqualTo(range.min())
				.isLessThan(range.max());

			previous = sample;
		}
	}

	@DataProvider
	public Object[][] ranges() {
		return new Object[][] {
			{new DoubleRange(0, 1)},
			{new DoubleRange(1, 2)},
			{new DoubleRange(1, 22)},
			{new DoubleRange(10, 23)},
			{new DoubleRange(-1, 2)},
			{new DoubleRange(-110, -2)},
			{new DoubleRange(-11, -5)}
		};
	}

	@Test(dataProvider = "triangles")
	public void triangular(final double a, final double c, final double b) {
		final var interval = new Interval(10, 20);
		final var range = new DoubleRange(interval.min(), interval.max());
		final var sampler = Samplers.triangular(a, c, b);

		final var observation = Observer
			.using(new StableRandomExecutor(123))
			.observe(
				Sample.repeat(200_000, samples -> samples.accept(
					sampler.sample(RandomRegistry.random(), range)
				)),
				Histogram.Partition.of(interval, 20)
			);

		// The small p-value accounts for the number of tested triangles.
		assertThat(observation)
			.usingHypothesisTester(new PearsonsChiSquared(0.001))
			.follows(new TriangularDistribution(
				interval.min() + a*interval.size(),
				interval.min() + c*interval.size(),
				interval.min() + b*interval.size()
			));
	}

	@Test(dataProvider = "triangles")
	public void triangularBoundaryValues(
		final double a,
		final double c,
		final double b
	) {
		final var range = new DoubleRange(0, 1);
		final var sampler = Samplers.triangular(a, c, b);

		assertThat(sampler.sample(constant(0), range))
			.isCloseTo(a, within(1e-12));
		assertThat(sampler.sample(constant(Math.nextDown(1.0)), range))
			.isCloseTo(b, within(1e-7))
			.isLessThan(1);
	}

	private static RandomGenerator constant(final double value) {
		return new RandomGenerator() {
			@Override
			public long nextLong() {
				throw new UnsupportedOperationException();
			}
			@Override
			public double nextDouble() {
				return value;
			}
		};
	}

	@DataProvider
	public Object[][] triangles() {
		return new Object[][] {
			{0.0, 0.5, 1.0},
			{0.0, 0.2, 1.0},
			{0.0, 0.0, 1.0},
			{0.0, 1.0, 1.0},
			{0.2, 0.3, 0.9},
			{0.25, 0.25, 0.75},
			{0.25, 0.75, 0.75}
		};
	}

	@Test(dataProvider = "gaussianParameters")
	public void gaussian(double mean, double stddev) {
		final var interval = new Interval(0, 10);
		final var range = new DoubleRange(interval.min(), interval.max());
		final var sampler = Samplers.gaussian(mean, stddev);

		final var observation = Observer
			.using(new StableRandomExecutor(123))
			.observe(
				consumer -> {
					final var random = RandomRegistry.random();
					for (int i = 0; i < 1_000_000; ++i) {
						consumer.accept(sampler.sample(random, range));
					}
				},
				Histogram.Partition.of(interval, 20)
			);

		assertThat(observation)
			.withinRange(interval)
			.isNormal(mean, stddev);
	}

	@DataProvider
	public static Object[][] gaussianParameters() {
		return new Object[][] {
			{5.0, 2.0},
			{2.0, 1.0},
			{7.0, 5.0}
		};
	}

}
