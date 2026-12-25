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

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static io.jenetics.distassert.assertion.Assertions.assertThat;

import java.util.Random;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.jenetics.distassert.observation.Histogram;
import io.jenetics.distassert.observation.Interval;
import io.jenetics.distassert.observation.Sample;
import io.jenetics.distassert.observation.Sampler;

/**
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 */
public class AssertionsTest {

	@Test(dataProvider = "tester")
	public void assertUniformDistribution(
		final HypothesisTester tester,
		final int count
	) {
		final var observation = Sampler.observe(
			samples -> samples.acceptAll(new Random(123).doubles(count)),
			Histogram.Partition.of(0, 1, 20)
		);

		assertThat(observation)
			.usingHypothesisTester(tester)
			.isUniform();
	}

	@Test(dataProvider = "tester")
	public void assertNormalDistribution(
		final HypothesisTester tester,
		final int count
	) {
		final var random = new Random(1234);
		final var interval = new Interval(-10, 10);

		final var observation = Sampler.observe(
			Sample.repeat(count, samples ->
				samples.accept(random.nextGaussian())
			),
			Histogram.Partition.of(interval, 20)
		);

		assertThat(observation)
			.usingHypothesisTester(tester)
			.withinRange(interval)
			.isNormal(0, 1);
	}

	@Test(dataProvider = "outliers")
	public void rejectResidual(final double outlier) {
		final var observation = Sampler.observe(
			samples -> samples
				.acceptAll(new Random(123).doubles(10_000))
				.accept(outlier),
			Histogram.Partition.of(0, 1, 20)
		);

		assertThatThrownBy(() -> assertThat(observation).isUniform())
			.isInstanceOf(AssertionError.class)
			.hasMessageContaining("outside the histogram interval");
		assertThatThrownBy(() -> assertThat(observation.histogram()).isUniform())
			.isInstanceOf(AssertionError.class)
			.hasMessageContaining("outside the histogram interval");

		assertThat(observation).ignoringResidual().isUniform();
		assertThat(observation.histogram()).ignoringResidual().isUniform();
	}

	@DataProvider
	public Object[][] outliers() {
		return new Object[][] {{-0.5}, {1.0}, {5.0}};
	}

	@DataProvider
	public Object[][] tester() {
		return new Object[][] {
			{new PearsonsChiSquared(0.5), 1_000_000},
			{new YatesChiSquared(0.05), 1_000},
		};
	}

}
