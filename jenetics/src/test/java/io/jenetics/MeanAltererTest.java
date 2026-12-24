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

import static io.jenetics.TestUtils.diff;
import static io.jenetics.TestUtils.newDoubleGenePopulation;
import static io.jenetics.distassert.assertion.Assertions.assertThat;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.jenetics.distassert.assertion.PearsonsChiSquared;
import io.jenetics.distassert.distribution.EmpiricalDistribution;
import io.jenetics.distassert.observation.Histogram;
import io.jenetics.distassert.observation.Observer;
import io.jenetics.distassert.observation.Sample;
import io.jenetics.util.ISeq;
import io.jenetics.util.MSeq;
import io.jenetics.util.StableRandomExecutor;

/**
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 */
public class MeanAltererTest extends AltererTester {

	@Override
	public Alterer<DoubleGene, Double> newAlterer(final double p) {
		return new MeanAlterer<>(p);
	}

	@Test
	public void recombinate() {
		final int ngenes = 11;
		final int nchromosomes = 9;
		final int npopulation = 100;
		final ISeq<Phenotype<DoubleGene, Double>> p1 =
			newDoubleGenePopulation(ngenes, nchromosomes, npopulation);

		final MSeq<Phenotype<DoubleGene, Double>> p2 = p1.copy();
		final int[] selected = new int[]{3, 34};

		final MeanAlterer<DoubleGene, Double> crossover = new MeanAlterer<>(0.1);
		crossover.recombine(p2, selected, 3);

		Assert.assertEquals(diff(p1, p2), ngenes);
	}

	@Test(dataProvider = "alterProbabilityParameters")
	public void alterProbability(
		final Integer ngenes,
		final Integer nchromosomes,
		final Integer npopulation,
		final Double p
	) {
		final ISeq<Phenotype<DoubleGene, Double>> population =
			newDoubleGenePopulation(ngenes, nchromosomes, npopulation);

		final var observation = Observer
			.using(new StableRandomExecutor(123456789))
			.observe(
				Sample.repeat(100, samples -> {
					final long alterations = new MeanAlterer<DoubleGene, Double>(p)
						.alter(population, 1)
						.alterations();
					samples.accept(alterations);
				}),
				// One bucket for every possible number of altered individuals.
				Histogram.Partition.of(-0.5, npopulation + 0.5, npopulation + 1)
			);

		// Every individual is altered with probability p.
		final var distribution = EmpiricalDistribution.of(
			observation.histogram().partition(),
			binomial(npopulation, p)
		);

		// The small p-value accounts for the number of tested parameters.
		assertThat(observation)
			.usingHypothesisTester(new PearsonsChiSquared(0.001))
			.follows(distribution);
	}

	/**
	 * Return the probabilities of the binomial distribution for 0 to n.
	 */
	private static double[] binomial(final int n, final double p) {
		final var result = new double[n + 1];
		result[0] = Math.pow(1 - p, n);
		for (int k = 1; k <= n; ++k) {
			result[k] = result[k - 1]*(n - k + 1)/k*p/(1 - p);
		}
		return result;
	}

	@DataProvider(name = "alterProbabilityParameters")
	public Object[][] alterProbabilityParameters() {
		return TestUtils.alterProbabilityParameters();
	}
}
