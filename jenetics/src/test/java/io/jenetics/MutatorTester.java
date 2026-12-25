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
import io.jenetics.distassert.distribution.DiscreteDistribution;
import io.jenetics.distassert.observation.Observer;
import io.jenetics.distassert.observation.Sample;
import io.jenetics.util.ISeq;
import io.jenetics.util.StableRandomExecutor;

/**
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 */
public abstract class MutatorTester extends AltererTester {

	@Test(dataProvider = "alterCountParameters")
	public void alterCount(
		final Integer ngenes,
		final Integer nchromosomes,
		final Integer npopulation
	) {
		final ISeq<Phenotype<DoubleGene, Double>> p1 =
			newDoubleGenePopulation(ngenes, nchromosomes, npopulation);

		final Alterer<DoubleGene, Double> mutator = newAlterer(0.01);
		final AltererResult<DoubleGene, Double> result = mutator.alter(p1, 1);

		int mutations = result.alterations();
		int difference = diff(p1, result.population());

		Assert.assertEquals(
			mutations, difference,
			String.format("diff=%s, mutations=%s", difference, mutations)
		);
	}

	@Test(dataProvider = "alterProbabilityParameters", groups = {"statistics"})
	public void alterProbability(
		final Integer ngenes,
		final Integer nchromosomes,
		final Integer npopulation,
		final Double p
	) {
		final ISeq<Phenotype<DoubleGene, Double>> population =
			newDoubleGenePopulation(ngenes, nchromosomes, npopulation);

		// The mutator to test.
		final Alterer<DoubleGene, Double> mutator = newAlterer(p);

		final var distribution = individualAlterations(ngenes, nchromosomes, p);

		// The individuals are altered independently of each other. Altering them
		// one by one gives the alteration count of every single individual.
		final var observation = Observer
			.using(new StableRandomExecutor(123456789))
			.observe(
				Sample.repeat(100, samples -> {
					for (var individual : population) {
						samples.accept(
							mutator.alter(ISeq.of(individual), 1).alterations()
						);
					}
				}),
				distribution.partition()
			);

		// Without possible alterations, there is no distribution to test.
		if (distribution.max() == 0) {
			Assert.assertEquals(observation.statistics().max(), 0.0);
			return;
		}

		// The small p-value accounts for the number of tested parameters.
		assertThat(observation)
			.usingHypothesisTester(new PearsonsChiSquared(0.001))
			.follows(distribution);
	}

	/**
	 * Return the distribution of the alteration count of one individual. The
	 * mutator selects the individual and each of its chromosomes with the
	 * probability <em>p<sup>1/3</sup></em>. Since the genes of one individual
	 * are not altered independently, the count is not binomially distributed.
	 */
	private DiscreteDistribution individualAlterations(
		final int ngenes,
		final int nchromosomes,
		final double p
	) {
		final double p3 = Math.pow(p, 1.0/3.0);
		final var chromosome = select(
			p3, chromosomeAlterations(ngenes, p3).probabilities()
		);

		// The probabilities of a sum are the convolution of the probabilities.
		var genotype = new double[] {1};
		for (int i = 0; i < nchromosomes; ++i) {
			genotype = convolve(genotype, chromosome);
		}

		return DiscreteDistribution.of(select(p3, genotype));
	}

	/**
	 * Return the distribution of the alteration count of one chromosome, which
	 * has been selected for mutation.
	 *
	 * @param ngenes the number of genes of the chromosome
	 * @param p the probability parameter of the chromosome mutation method
	 * @return the distribution of the alteration count
	 */
	protected DiscreteDistribution
	chromosomeAlterations(final int ngenes, final double p) {
		return DiscreteDistribution.binomial(ngenes, p);
	}

	/**
	 * The count is taken with probability {@code p}, and is zero otherwise.
	 */
	private static double[] select(final double p, final double[] probabilities) {
		final var result = new double[probabilities.length];
		for (int i = 0; i < result.length; ++i) {
			result[i] = p*probabilities[i];
		}
		result[0] += 1 - p;
		return result;
	}

	private static double[] convolve(final double[] a, final double[] b) {
		final var result = new double[a.length + b.length - 1];
		for (int i = 0; i < a.length; ++i) {
			for (int j = 0; j < b.length; ++j) {
				result[i + j] += a[i]*b[j];
			}
		}
		return result;
	}

	@DataProvider(name = "alterCountParameters")
	public Object[][] alterCountParameters() {
		return TestUtils.alterCountParameters();
	}

	@DataProvider(name = "alterProbabilityParameters")
	public Object[][] alterProbabilityParameters() {
		return TestUtils.alterProbabilityParameters();
	}

}
