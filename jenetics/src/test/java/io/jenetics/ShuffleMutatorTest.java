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
import static org.assertj.core.api.Assertions.assertThatNoException;
import static io.jenetics.TestUtils.newDoubleGenePopulation;

import java.util.Random;
import java.util.random.RandomGenerator;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.jenetics.distassert.distribution.DiscreteDistribution;
import io.jenetics.stat.Sampler;
import io.jenetics.util.ISeq;
import io.jenetics.util.MSeq;
import io.jenetics.util.Statistics;

/**
 * @author <a href="mailto:feichtenschlager10@gmail.com">Paul Feichtenschlager</a>
 */
public class ShuffleMutatorTest extends MutatorTester {

	@Override
	public Alterer<DoubleGene, Double> newAlterer(double p) {
		return new ShuffleMutator<>(p);
	}

	@Override
	protected DiscreteDistribution
	chromosomeAlterations(final int ngenes, final double p) {
		// Chromosomes with one gene are not altered.
		if (ngenes == 1) {
			return DiscreteDistribution.of(1);
		}

		// Number of ranges [a, b), 0 <= a < b <= ngenes, with length k.
		final var counts = new double[ngenes + 1];
		for (int k = 1; k <= ngenes; ++k) {
			counts[k] = ngenes + 1 - k;
		}
		return DiscreteDistribution.of(counts);
	}

	@Test
	public void generator() {
		final var random = RandomGenerator.getDefault();
		for (int i = 0; i < 10_000; ++i) {
			assertThatNoException().isThrownBy(() ->
				ShuffleMutator.RangeRandom.UNIFORM.newRange(random, 100)
			);
		}
	}

	@Test
	public void samplerRangeRandom() {
		final var random = new Random(123);
		final var ranges = ShuffleMutator.RangeRandom.of(Sampler.UNIFORM);

		for (int length = 2; length <= 10; ++length) {
			int min = length;
			int max = 0;
			for (int i = 0; i < 1_000; ++i) {
				final var range = ranges.newRange(random, length);
				min = Math.min(min, range.a());
				max = Math.max(max, range.b());
			}
			assertThat(min).isEqualTo(0);
			assertThat(max).isEqualTo(length);
		}
	}

	@Override
	@Test(dataProvider = "alterCountParameters")
	public void alterCount(
		final Integer ngenes,
		final Integer nchromosomes,
		final Integer npopulation
	) {
		final ISeq<Phenotype<DoubleGene, Double>> p1 =
			newDoubleGenePopulation(ngenes, nchromosomes, npopulation);

		final MSeq<Phenotype<DoubleGene, Double>> p2 = p1.copy();
		Assert.assertEquals(p2, p1);

		final Alterer<DoubleGene, Double> mutator = newAlterer(0.01);

		final int alterations = mutator.alter(p2, 1).alterations();
		//final int diff = diff(p1, p2);

		if (ngenes == 1) {
			Assert.assertEquals(alterations, 0);
		}
	}

	@Override
	@Test(dataProvider = "alterProbabilityParameters", groups = Statistics.GROUP)
	public void alterProbability(
		final Integer ngenes,
		final Integer nchromosomes,
		final Integer npopulation,
		final Double p
	) {
		super.alterProbability(ngenes, nchromosomes, npopulation, p);
	}

	@Override
	@DataProvider(name = "alterProbabilityParameters")
	public Object[][] alterProbabilityParameters() {
		return new Object[][] {
			//    ngenes,       nchromosomes     npopulation
			{180, 1,  150, 0.15},
			{180, 2,  150, 0.15},
			{180, 15, 150, 0.15},

			{180, 1,  150, 0.5},
			{180, 2,  150, 0.5},
			{180, 15, 150, 0.5},

			{180, 1,  150, 0.85},
			{180, 2,  150, 0.85},
			{180, 15, 150, 0.85}
		};
	}

}
