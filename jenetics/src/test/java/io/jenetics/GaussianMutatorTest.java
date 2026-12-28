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
package io.jenetics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static io.jenetics.distassert.assertion.Assertions.assertThat;

import java.util.Random;
import java.util.random.RandomGenerator;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.jenetics.distassert.observation.Histogram;
import io.jenetics.distassert.observation.Interval;
import io.jenetics.distassert.observation.Observer;
import io.jenetics.distassert.observation.Sample;
import io.jenetics.util.DoubleRange;
import io.jenetics.util.RandomRegistry;
import io.jenetics.util.StableRandomExecutor;

/**
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 */
public class GaussianMutatorTest extends MutatorTester {

	@Override
	public Alterer<DoubleGene, Double> newAlterer(double p) {
		return new GaussianMutator<>(p);
	}

	@Test
	public void mutate() {
		final var interval = new Interval(-10, 10);
		final var range = new DoubleRange(interval.min(), interval.max());
		final var shape = new GaussianMutator.Shape(0, 1.0);
		final var stddev = shape.stddev(range);
		final var mean = shape.mean(range);

		final var gene = DoubleGene.of(interval.min(), interval.max());
		final var mutator = new GaussianMutator<DoubleGene, Double>(shape);

		final var observation = Observer
			.using(new StableRandomExecutor(123))
			.observe(
				Sample.repeat(
					100_000,
					sample -> sample.accept(
						mutator
							.mutate(gene, RandomRegistry.random())
							.allele()
					)
				),
				Histogram.Partition.of(interval, 20)
			);

		assertThat(observation)
			.withinRange(interval)
			.isNormal(mean, stddev);
	}

	@Test(dataProvider = "shapes")
	public void mean(
		final double min,
		final double max,
		final double shift,
		final double expected
	) {
		final var shape = new GaussianMutator.Shape(shift, 5);
		final var range = new DoubleRange(min, max);
		assertThat(shape.mean(range)).isEqualTo(expected);
	}

	@DataProvider
	public Object[][] shapes() {
		return new Object[][] {
			// min, max, shift, expected mean
			{0.0, 10.0, -1.0, 0.0},
			{0.0, 10.0, 0.0, 5.0},
			{0.0, 10.0, 1.0, 10.0},
			{-10.0, 10.0, -1.0, -10.0},
			{-10.0, 10.0, 0.0, 0.0},
			{-10.0, 10.0, 0.5, 5.0},
			{-10.0, 10.0, 1.0, 10.0},
			{10.0, 12.0, 0.0, 11.0},
			{-12.0, -10.0, 0.0, -11.0},
			{100.0, 200.0, 0.5, 175.0}
		};
	}

	@Test(dataProvider = "ranges")
	public void mutateIsCenteredInRange(final double min, final double max) {
		final var mutator = new GaussianMutator<DoubleGene, Double>();
		final var gene = DoubleGene.of(min, min, max);
		final var random = new Random(123);

		final int samples = 10_000;
		double sum = 0;
		for (int i = 0; i < samples; ++i) {
			final var mutated = mutator.mutate(gene, random);
			assertThat(mutated.isValid()).isTrue();
			sum += mutated.allele();
		}

		// The default shape is symmetric around the center of the range.
		assertThat(sum/samples)
			.isCloseTo(min + (max - min)/2.0, within((max - min)*0.02));
	}

	@DataProvider
	public Object[][] ranges() {
		return new Object[][] {
			{0.0, 10.0},
			{-10.0, 10.0},
			{10.0, 11.0},
			{-11.0, -10.0},
			{100.0, 200.0}
		};
	}

	@Test
	public void mutateInvalidGene() {
		final var mutator = new GaussianMutator<DoubleGene, Double>() {
			public DoubleGene mutate(
				final DoubleGene gene,
				final RandomGenerator random
			) {
				return super.mutate(gene, random);
			}
		};

		final DoubleGene gene = DoubleGene.of(0.9, 5, 1);
		assertThat(gene.isValid()).isFalse();

		assertThat(mutator.mutate(gene, RandomRegistry.random()))
			.isSameAs(gene);
	}

}

