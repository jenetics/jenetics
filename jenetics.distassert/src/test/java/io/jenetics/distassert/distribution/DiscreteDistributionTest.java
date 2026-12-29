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
package io.jenetics.distassert.distribution;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Random;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.jenetics.distassert.assertion.Assertions;
import io.jenetics.distassert.observation.Histogram;
import io.jenetics.distassert.observation.Interval;

/**
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 */
public class DiscreteDistributionTest {

	@Test
	public void functions() {
		final var dist = DiscreteDistribution.of(1, 0, 2, 1);

		assertThat(dist.max()).isEqualTo(3);
		assertThat(dist.probabilities()).containsExactly(0.25, 0, 0.5, 0.25);
		assertThat(dist.domain()).isEqualTo(new Interval(-0.5, 3.5));

		final var pdf = dist.pdf();
		assertThat(pdf.apply(-1)).isEqualTo(0);
		assertThat(pdf.apply(0)).isEqualTo(0.25);
		assertThat(pdf.apply(1.5)).isEqualTo(0);
		assertThat(pdf.apply(2)).isEqualTo(0.5);
		assertThat(pdf.apply(4)).isEqualTo(0);

		final var cdf = dist.cdf();
		assertThat(cdf.apply(Double.NEGATIVE_INFINITY)).isEqualTo(0);
		assertThat(cdf.apply(-0.5)).isEqualTo(0);
		assertThat(cdf.apply(0)).isEqualTo(0.25);
		assertThat(cdf.apply(1.9)).isEqualTo(0.25);
		assertThat(cdf.apply(2)).isEqualTo(0.75);
		assertThat(cdf.apply(3)).isEqualTo(1);
		assertThat(cdf.apply(Double.POSITIVE_INFINITY)).isEqualTo(1);

		final var icdf = dist.icdf();
		assertThat(icdf.apply(0)).isEqualTo(0);
		assertThat(icdf.apply(0.25)).isEqualTo(0);
		assertThat(icdf.apply(0.26)).isEqualTo(2);
		assertThat(icdf.apply(1)).isEqualTo(3);
	}

	@Test
	public void partition() {
		final var dist = DiscreteDistribution.binomial(11_500, 0.3);
		final var partition = dist.partition();
		final var probabilities = dist.probabilities();
		final var cdf = dist.cdf();

		assertThat(partition.size()).isEqualTo(11_501);
		for (int k = 0; k <= dist.max(); ++k) {
			assertThat(partition.indexOf(k)).isEqualTo(k);
			assertThat(partition.get(k)).isEqualTo(new Interval(k - 0.5, k + 0.5));
			assertThat(cdf.probability(partition.get(k)))
				.isCloseTo(probabilities[k], within(1e-14));
		}
	}

	@Test(dataProvider = "binomials")
	public void binomial(final int n, final double p) {
		final var probabilities = DiscreteDistribution.binomial(n, p).probabilities();

		// Exact calculation: C(n, k)*p^k*(1 - p)^(n - k)
		final var mc = new MathContext(50);
		final var bp = new BigDecimal(p);
		final var bq = BigDecimal.ONE.subtract(bp);
		var binomial = BigDecimal.ONE;
		for (int k = 0; k <= n; ++k) {
			final var expected = binomial
				.multiply(bp.pow(k, mc), mc)
				.multiply(bq.pow(n - k, mc), mc)
				.doubleValue();

			assertThat(probabilities[k]).isCloseTo(expected, within(1e-14));
			binomial = binomial
				.multiply(BigDecimal.valueOf(n - k), mc)
				.divide(BigDecimal.valueOf(k + 1), mc);
		}
	}

	@DataProvider
	public Object[][] binomials() {
		return new Object[][] {
			{0, 0.3}, {1, 0.3}, {10, 0}, {10, 1}, {10, 0.5}, {150, 0.15},
			{150, 1e-10}, {150, Math.nextDown(1.0)}, {5000, 0.99}
		};
	}

	@Test
	public void follows() {
		final var random = new Random(123);
		final var dist = DiscreteDistribution.binomial(20, 0.3);
		final var histogram = new Histogram.Builder(dist.partition());
		for (int i = 0; i < 10_000; ++i) {
			int count = 0;
			for (int j = 0; j < 20; ++j) {
				if (random.nextDouble() < 0.3) {
					++count;
				}
			}
			histogram.accept(count);
		}

		final var observation = histogram.build();
		Assertions.assertThat(observation).follows(dist);
		assertThatThrownBy(() ->
			Assertions.assertThat(observation)
				.follows(DiscreteDistribution.binomial(20, 0.32)))
			.isInstanceOf(AssertionError.class);
	}

	@Test
	public void invalidArguments() {
		for (var weights : new double[][] {
			{}, {0, 0}, {1, -1}, {1, Double.NaN}, {Double.POSITIVE_INFINITY},
			{Double.MAX_VALUE, Double.MAX_VALUE}})
		{
			assertThatThrownBy(() -> DiscreteDistribution.of(weights))
				.isInstanceOf(IllegalArgumentException.class);
		}

		assertThatThrownBy(() -> DiscreteDistribution.binomial(-1, 0.5))
			.isInstanceOf(IllegalArgumentException.class);
		for (var p : new double[] {-0.1, 1.1, Double.NaN}) {
			assertThatThrownBy(() -> DiscreteDistribution.binomial(1, p))
				.isInstanceOf(IllegalArgumentException.class);
			assertThatThrownBy(() -> DiscreteDistribution.of(1, 1).icdf().apply(p))
				.isInstanceOf(IllegalArgumentException.class);
		}
	}

	@Test
	public void equalsAndHashCode() {
		final var dist = DiscreteDistribution.of(1, 3);
		assertThat(dist).isEqualTo(DiscreteDistribution.of(2, 6))
			.hasSameHashCodeAs(DiscreteDistribution.of(2, 6))
			.isNotEqualTo(DiscreteDistribution.of(3, 1));
	}

}
