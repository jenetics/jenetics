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

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.jenetics.distassert.observation.Interval;

/**
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 */
public class TriangularDistributionTest {

	@Test
	public void values() {
		final var dist = new TriangularDistribution(1, 2, 5);
		assertThat(dist.domain()).isEqualTo(new Interval(1, 5));

		final var pdf = dist.pdf();
		assertThat(pdf.apply(0.9)).isEqualTo(0);
		assertThat(pdf.apply(1)).isEqualTo(0);
		assertThat(pdf.apply(1.5)).isCloseTo(0.25, within(1e-12));
		assertThat(pdf.apply(2)).isCloseTo(0.5, within(1e-12));
		assertThat(pdf.apply(3.5)).isCloseTo(0.25, within(1e-12));
		assertThat(pdf.apply(5)).isEqualTo(0);
		assertThat(pdf.apply(5.1)).isEqualTo(0);

		final var cdf = dist.cdf();
		assertThat(cdf.apply(Double.NEGATIVE_INFINITY)).isEqualTo(0);
		assertThat(cdf.apply(1)).isEqualTo(0);
		assertThat(cdf.apply(1.5)).isCloseTo(0.0625, within(1e-12));
		assertThat(cdf.apply(2)).isCloseTo(0.25, within(1e-12));
		assertThat(cdf.apply(3.5)).isCloseTo(0.8125, within(1e-12));
		assertThat(cdf.apply(5)).isEqualTo(1);
		assertThat(cdf.apply(Double.POSITIVE_INFINITY)).isEqualTo(1);
	}

	@Test(dataProvider = "triangles")
	public void consistency(final double a, final double c, final double b) {
		final var dist = new TriangularDistribution(a, c, b);
		final var pdf = dist.pdf();
		final var cdf = dist.cdf();
		final var icdf = dist.icdf();

		// The CDF must be the integral of the PDF.
		final int n = 100_000;
		final double dx = (b - a)/n;
		double sum = 0;
		for (int i = 0; i < n; ++i) {
			sum += pdf.apply(a + (i + 0.5)*dx)*dx;
			if (i%1000 == 0) {
				assertThat(cdf.apply(a + (i + 1)*dx)).isCloseTo(sum, within(1e-6));
			}
		}
		assertThat(sum).isCloseTo(1, within(1e-6));

		for (int i = 0; i <= 100; ++i) {
			final double p = i/100.0;
			assertThat(cdf.apply(icdf.apply(p))).isCloseTo(p, within(1e-12));
		}
		assertThat(icdf.apply(0)).isCloseTo(a, within(1e-12));
		assertThat(icdf.apply(1)).isEqualTo(b);
	}

	@DataProvider
	public Object[][] triangles() {
		return new Object[][] {
			{0.0, 0.5, 1.0}, {1.0, 2.0, 5.0}, {-3.0, -1.0, 2.0},
			{1.0, 1.0, 3.0}, {1.0, 3.0, 3.0}
		};
	}

	@Test
	public void invalidArguments() {
		for (var t : new double[][] {
			{1, 1, 1}, {2, 1.5, 1}, {0, -1, 1}, {0, 2, 1}, {Double.NaN, 0, 1},
			{0, Double.NaN, 1}, {0, 0.5, Double.POSITIVE_INFINITY}})
		{
			assertThatThrownBy(() -> new TriangularDistribution(t[0], t[1], t[2]))
				.isInstanceOf(IllegalArgumentException.class);
		}
		for (var p : new double[] {-0.1, 1.1, Double.NaN}) {
			assertThatThrownBy(() ->
				new TriangularDistribution(0, 0.5, 1).icdf().apply(p))
				.isInstanceOf(IllegalArgumentException.class);
		}
	}

}
