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
package io.jenetics.ext;

import static io.jenetics.distassert.assertion.Assertions.assertThat;

import java.util.Random;
import java.util.stream.IntStream;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.jenetics.DoubleGene;
import io.jenetics.distassert.assertion.PearsonsChiSquared;
import io.jenetics.distassert.distribution.Cdf;
import io.jenetics.distassert.distribution.Distribution;
import io.jenetics.distassert.distribution.Pdf;
import io.jenetics.distassert.observation.Histogram;
import io.jenetics.distassert.observation.Interval;
import io.jenetics.distassert.observation.Observer;
import io.jenetics.distassert.observation.Sample;
import io.jenetics.util.MSeq;
import io.jenetics.util.RandomRegistry;
import io.jenetics.util.StableRandomExecutor;

/**
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 * @version 3.5
 * @since 3.5
 */
public class SimulatedBinaryCrossoverTest {

	@Test(dataProvider = "crossovers")
	public void crossover(
		final double first,
		final double second,
		final double sample,
		final boolean lower,
		final double expected
	) {
		final var random = new Random() {
			@Override
			public int nextInt() {
				return Integer.MIN_VALUE;
			}

			@Override
			public double nextDouble() {
				return sample;
			}

			@Override
			public boolean nextBoolean() {
				return lower;
			}
		};

		RandomRegistry.with(random).run(() -> {
			final var that = MSeq.of(DoubleGene.of(first, -10, 10));
			final var other = MSeq.of(DoubleGene.of(second, -10, 10));
			final var crossover =
				new SimulatedBinaryCrossover<DoubleGene, Double>(1, 0);

			Assert.assertEquals(crossover.crossover(that, other), 1);
			Assert.assertEquals(that.get(0).doubleValue(), expected, 1e-12);
			Assert.assertEquals(other.get(0).doubleValue(), second);
		});
	}

	@DataProvider
	public Object[][] crossovers() {
		return new Object[][] {
			{2.0, 6.0, 0.25, true, 3.0},
			{2.0, 6.0, 0.25, false, 5.0},
			{2.0, 6.0, 0.5, true, 2.0},
			{2.0, 6.0, 0.5, false, 6.0},
			{2.0, 6.0, 0.75, true, 0.0},
			{2.0, 6.0, 0.75, false, 8.0},
			{6.0, 2.0, 0.25, true, 3.0},
			{6.0, 2.0, 0.25, false, 5.0},
			{-6.0, -2.0, 0.25, true, -5.0},
			{-6.0, -2.0, 0.25, false, -3.0},
			{4.0, 4.0, 0.25, true, 4.0},
			{4.0, 4.0, 0.25, false, 4.0}
		};
	}

	/**
	 * The distribution of a gene created by the crossover. Its distance to the
	 * mean of the parents is {@code beta} times the distance of the parents to
	 * their mean. Both directions have the same probability. The spread factor
	 * {@code beta} has the density
	 * <pre>
	 *     0.5*(c + 1)*beta^c          for beta &lt;= 1 and
	 *     0.5*(c + 1)/beta^(c + 2)    for beta &gt; 1,
	 * </pre>
	 * where {@code c} is the contiguity.
	 */
	private record ChildDistribution(double mean, double radius, double contiguity)
		implements Distribution
	{
		@Override
		public Pdf pdf() {
			return x -> {
				final double beta = Math.abs(x - mean)/radius;
				final double density = 0.5*(contiguity + 1)*(
					beta <= 1
						? Math.pow(beta, contiguity)
						: Math.pow(beta, -contiguity - 2)
				);
				return density/(2*radius);
			};
		}

		@Override
		public Cdf cdf() {
			return x -> {
				final double beta = Math.abs(x - mean)/radius;
				final double probability = beta <= 1
					? 0.5*Math.pow(beta, contiguity + 1)
					: 1 - 0.5*Math.pow(beta, -contiguity - 1);
				return 0.5 + 0.5*Math.signum(x - mean)*probability;
			};
		}
	}

	@Test(dataProvider = "parents")
	public void childDistribution(
		final double first,
		final double second,
		final double contiguity
	) {
		final var crossover =
			new SimulatedBinaryCrossover<DoubleGene, Double>(1, contiguity);

		final var distribution = new ChildDistribution(
			(first + second)/2,
			Math.abs(first - second)/2,
			contiguity
		);

		// The outer buckets are unbounded, since the created genes can be far
		// away from the parents. They also contain the limits of the genes.
		final var partition = new Histogram.Partition(
			new Interval(Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY),
			IntStream.rangeClosed(-12, 12)
				.mapToDouble(i -> distribution.mean + distribution.radius*i/4.0)
				.toArray()
		);

		final var observation = Observer
			.using(new StableRandomExecutor(123))
			.observe(
				Sample.repeat(100_000, samples -> {
					final var that = MSeq.of(DoubleGene.of(first, -1000, 1000));
					final var other = MSeq.of(DoubleGene.of(second, -1000, 1000));

					// A gene is altered with a probability of 0.5.
					while (crossover.crossover(that, other) == 0);
					samples.accept(that.get(0).doubleValue());
				}),
				partition
			);

		// The small p-value accounts for the number of tested parameters.
		assertThat(observation)
			.usingHypothesisTester(new PearsonsChiSquared(0.001))
			.follows(distribution);
	}

	@DataProvider
	public Object[][] parents() {
		return new Object[][] {
			{2.0, 6.0, 0.0},
			{2.0, 6.0, 2.5},
			{6.0, 2.0, 2.5},
			{-2.0, -6.0, 2.5},
			{-30.0, 10.0, 2.5},
			{2.0, 6.0, 5.0}
		};
	}

}
