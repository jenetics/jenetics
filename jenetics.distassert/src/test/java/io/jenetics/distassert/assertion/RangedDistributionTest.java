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

import static java.lang.Double.POSITIVE_INFINITY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.apache.commons.math4.legacy.analysis.integration.SimpsonIntegrator;
import org.assertj.core.data.Offset;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.jenetics.distassert.distribution.EmpiricalDistribution;
import io.jenetics.distassert.distribution.NormalDistribution;
import io.jenetics.distassert.observation.Interval;

/**
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 */
public class RangedDistributionTest {

	@Test(dataProvider = "ranges")
	public void pdfAndCdf(final Interval interval) {
		final var normal = new NormalDistribution(5, 2);
		final var ranged = RangedDistribution.of(normal, interval);

		final var pdf = ranged.pdf();
		final var cdf = ranged.cdf();

		assertThat(cdf.apply(interval.min())).isEqualTo(0.0);
		assertThat(cdf.apply(interval.max())).isEqualTo(1.0);

		// The CDF must be the integral of the PDF.
		for (int i = 1; i <= 10; ++i) {
			final var x = interval.min() + interval.size()*i/10.0;
			final var area = new SimpsonIntegrator()
				.integrate(1_000_000, pdf::apply, interval.min(), x);

			assertThat(cdf.apply(x)).isCloseTo(area, Offset.offset(1.0e-5));
		}
	}

	@DataProvider
	public Object[][] ranges() {
		return new Object[][] {
			{new Interval(0, 10)},
			{new Interval(5, 6)},
			{new Interval(-3, 4)},
			{new Interval(8, 12)}
		};
	}

	@Test
	public void infiniteRange() {
		final var cdf = RangedDistribution
			.of(new NormalDistribution(0, 1), new Interval(0, POSITIVE_INFINITY))
			.cdf();

		assertThat(cdf.apply(0)).isEqualTo(0.0);
		assertThat(cdf.apply(1)).isCloseTo(0.6826894921, Offset.offset(1.0e-9));
		assertThat(cdf.apply(POSITIVE_INFINITY)).isEqualTo(1.0);
	}

	@Test
	public void empiricalDistribution() {
		final var uniform = EmpiricalDistribution
			.of(new Interval(0, 10), 1.0, 1.0, 1.0, 1.0, 1.0);
		final var cdf = RangedDistribution.of(uniform, new Interval(0, 5)).cdf();

		assertThat(cdf.apply(2.5)).isCloseTo(0.5, Offset.offset(1.0e-9));
	}

	@Test
	public void rangeWithoutProbability() {
		assertThatThrownBy(() ->
			RangedDistribution.of(
				new NormalDistribution(0, 1),
				new Interval(100, 110)
			)
		).isInstanceOf(IllegalArgumentException.class);
	}

}
