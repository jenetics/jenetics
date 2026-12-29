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
package io.jenetics.distassert.assertion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Random;

import org.assertj.core.data.Offset;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.jenetics.distassert.assertion.HypothesisTester.Accept;
import io.jenetics.distassert.assertion.HypothesisTester.Reject;
import io.jenetics.distassert.assertion.PooledCells.Cell;
import io.jenetics.distassert.distribution.EmpiricalDistribution;
import io.jenetics.distassert.distribution.NormalDistribution;
import io.jenetics.distassert.distribution.UniformDistribution;
import io.jenetics.distassert.observation.Histogram;
import io.jenetics.distassert.observation.Histogram.Buckets;
import io.jenetics.distassert.observation.Histogram.Partition;
import io.jenetics.distassert.observation.Interval;
import io.jenetics.distassert.observation.Sample;
import io.jenetics.distassert.observation.Sampler;

/**
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 */
public class ChiSquaredTest {

	private static Histogram histogram(final double max, final long... counts) {
		return new Histogram(
			new Buckets(Partition.of(0, max, counts.length), counts)
		);
	}

	@Test
	public void poolSparseBuckets() {
		final var partition = Partition.of(0, 7, 7);
		// Expected counts for 100 samples: 1, 2, 3, 80, 10, 3, 1.
		final var hypothesis = EmpiricalDistribution
			.of(partition, 1L, 2L, 3L, 80L, 10L, 3L, 1L);
		final var observation = histogram(7, 2, 1, 3, 79, 9, 4, 2);

		final var pooled = PooledCells.of(observation, hypothesis);
		assertThat(pooled.impossible()).isFalse();
		assertThat(pooled.degreesOfFreedom()).isEqualTo(2);

		final double[][] expected = {{6, 6}, {79, 80}, {15, 14}};
		assertThat(pooled.cells()).hasSize(expected.length);
		for (int i = 0; i < expected.length; ++i) {
			final Cell cell = pooled.cells().get(i);
			assertThat(cell.observed()).isEqualTo(expected[i][0]);
			assertThat(cell.expected())
				.isCloseTo(expected[i][1], Offset.offset(1.0e-9));
		}

		assertThat(PearsonsChiSquared.P0_05.chiSquared(observation, hypothesis))
			.isCloseTo(1/80.0 + 1/14.0, Offset.offset(1.0e-9));
		assertThat(YatesChiSquared.P0_05.chiSquared(observation, hypothesis))
			.isCloseTo(0.25/80.0 + 0.25/14.0, Offset.offset(1.0e-9));
	}

	@Test(dataProvider = "testers")
	public void perfectMatch(final ChiSquared tester) {
		final var observation = histogram(4, 25, 25, 25, 25);
		final var hypothesis = new UniformDistribution(new Interval(0, 4));

		assertThat(tester.chiSquared(observation, hypothesis)).isEqualTo(0.0);
		assertThat(tester.test(observation, hypothesis))
			.isInstanceOf(Accept.class);
	}

	@Test(dataProvider = "testers")
	public void rejectImpossibleSample(final ChiSquared tester) {
		// The probability of the last bucket is zero.
		final var observation = histogram(5, 25, 25, 25, 24, 1);
		final var hypothesis = new UniformDistribution(new Interval(0, 4));

		assertThat(tester.test(observation, hypothesis))
			.isInstanceOf(Reject.class);
	}

	@Test(dataProvider = "testers")
	public void rejectNotTestable(final ChiSquared tester) {
		final var tooFewSamples = histogram(4, 2, 2, 2, 2);
		final var oneBucket = histogram(4, 100);
		final var hypothesis = new UniformDistribution(new Interval(0, 4));

		for (var observation : new Histogram[]{tooFewSamples, oneBucket}) {
			final var result = tester.test(observation, hypothesis);
			assertThat(result).isInstanceOf(Reject.class);
			assertThat(result.message()).startsWith("Can't test");
		}
	}

	@Test(dataProvider = "testers")
	public void rejectEmptyObservation(final ChiSquared tester) {
		final var hypothesis = new UniformDistribution(new Interval(0, 4));
		assertThat(tester.test(histogram(4, 0, 0, 0, 0), hypothesis))
			.isInstanceOf(Reject.class);
	}

	@Test(dataProvider = "testers")
	public void rejectionRateOfSparseHistogram(final ChiSquared tester) {
		final var random = new Random(123);
		final var partition = Partition.of(-10, 10, 50);
		final int runs = 2_000;

		int rejected = 0;
		for (int i = 0; i < runs; ++i) {
			final var observation = new Histogram.Builder(partition)
				.accept(samples -> {
					for (int j = 0; j < 1_000; ++j) {
						samples.accept(random.nextGaussian());
					}
				})
				.build();

			final var result = tester
				.test(observation, new NormalDistribution(0, 1));
			if (result instanceof Reject) {
				++rejected;
			}
		}

		// Yates's correction is conservative, Pearson must match the p-value.
		final double rate = (double)rejected/runs;
		assertThat(rate).isLessThan(0.07);
		if (tester instanceof PearsonsChiSquared) {
			assertThat(rate).isGreaterThan(0.03);
		}
	}

	@Test
	public void rejectionRateOfEstimatedNormal() {
		final var random = new Random(123);
		final var partition = Partition.of(-4, 4, 12);
		final int runs = 2_000;

		int rejected = 0;
		for (int i = 0; i < runs; ++i) {
			final var observation = Sampler.observe(
				Sample.repeat(1_000, samples ->
					samples.accept(random.nextGaussian())
				),
				partition
			);
			try {
				Assertions.assertThat(observation).ignoringResidual().isNormal();
			} catch (AssertionError e) {
				++rejected;
			}
		}

		assertThat((double)rejected/runs).isBetween(0.03, 0.07);
	}

	@Test
	public void estimatedParametersReduceDegreesOfFreedom() {
		// Three cells: testable without, but not with two estimated parameters.
		final var observation = histogram(3, 30, 40, 30);
		final var hypothesis = new UniformDistribution(new Interval(0, 3));
		final var tester = PearsonsChiSquared.P0_05;

		assertThat(tester.test(observation, hypothesis, 0))
			.isInstanceOf(Accept.class);
		assertThat(tester.test(observation, hypothesis, 1))
			.isInstanceOf(Accept.class);
		assertThat(tester.test(observation, hypothesis, 2).message())
			.startsWith("Can't test");
		assertThatThrownBy(() -> tester.test(observation, hypothesis, -1))
			.isInstanceOf(IllegalArgumentException.class);
	}

	@DataProvider
	public Object[][] testers() {
		return new Object[][] {
			{PearsonsChiSquared.P0_05},
			{YatesChiSquared.P0_05}
		};
	}

}
