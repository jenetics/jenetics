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

import java.util.stream.DoubleStream;
import java.util.stream.IntStream;

import org.apache.commons.numbers.core.Sum;
import org.assertj.core.data.Offset;
import org.testng.annotations.Test;

import io.jenetics.distassert.observation.Histogram.Partition;
import io.jenetics.distassert.observation.Interval;

/**
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 */
public class EmpiricalDistributionTest {

	@Test
	public void pdf() {
		final var interval = new Interval(0, Math.PI);
		final var arguments = IntStream.rangeClosed(0, 100)
			.mapToDouble(i -> i/100.0*interval.size())
			.toArray();
		final var frequencies = DoubleStream.of(arguments)
			.map(Math::sin)
			.toArray();

		final var sum = Sum.of(frequencies).getAsDouble();

		final var distribution = EmpiricalDistribution.of(
			interval, frequencies
		);

		final var width = interval.size()/frequencies.length;
		final var pdf = distribution.pdf();
		for (var arg : arguments) {
			assertThat(pdf.apply(arg))
				.isCloseTo(Math.sin(arg)/(sum*width), Offset.offset(0.00001));
		}
	}

	@Test
	public void pdfIsDensity() {
		// Buckets with different widths: [0, 1), [1, 4) and [4, 10).
		final var partition = new Partition(new Interval(0, 10), 1, 4);
		final var distribution = EmpiricalDistribution.of(partition, 2L, 3L, 5L);
		final var pdf = distribution.pdf();

		assertThat(pdf.apply(-1)).isEqualTo(0.0);
		assertThat(pdf.apply(0.5)).isCloseTo(0.2, Offset.offset(1.0e-12));
		assertThat(pdf.apply(2)).isCloseTo(0.1, Offset.offset(1.0e-12));
		assertThat(pdf.apply(5)).isCloseTo(0.5/6, Offset.offset(1.0e-12));
		assertThat(pdf.apply(10)).isEqualTo(0.0);
	}

	@Test
	public void cdf() {
		final var interval = new Interval(0, Math.PI);
		final var arguments = IntStream.rangeClosed(0, 100)
			.mapToDouble(i -> i/100.0*interval.size())
			.toArray();
		final var frequencies = DoubleStream.of(arguments)
			.map(Math::sin)
			.toArray();

		final var distribution = EmpiricalDistribution.of(
			interval, frequencies
		);

		final var cdf = distribution.cdf();
		for (var arg : arguments) {
			assertThat(cdf.apply(arg))
				.isCloseTo((1 - Math.cos(arg))/2.0, Offset.offset(0.01));
		}
	}

}
