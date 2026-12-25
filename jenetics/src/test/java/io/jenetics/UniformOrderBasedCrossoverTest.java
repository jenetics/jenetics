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

import static io.jenetics.TestUtils.newPermutationDoubleGenePopulation;
import static io.jenetics.distassert.assertion.Assertions.assertThat;
import static io.jenetics.util.factories.Int;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.jenetics.distassert.assertion.PearsonsChiSquared;
import io.jenetics.distassert.distribution.DiscreteDistribution;
import io.jenetics.distassert.observation.Observer;
import io.jenetics.distassert.observation.Sample;
import io.jenetics.util.ISeq;
import io.jenetics.util.MSeq;
import io.jenetics.util.StableRandomExecutor;

/**
 * @author <a href="mailto:feichtenschlager10@gmail.com">Paul Feichtenschlager</a>
 */
public class UniformOrderBasedCrossoverTest {

	@Test(invocationCount = 10)
	public void crossover() {
		final UniformOderBasedCrossover<Integer, Double> pmco =
			new UniformOderBasedCrossover<>(1);

		final int length = 1000;
		final MSeq<Integer> alleles = MSeq.<Integer>ofLength(length).fill(Int());
		final ISeq<Integer> ialleles = alleles.toISeq();

		final MSeq<EnumGene<Integer>> that = alleles.map(i -> new EnumGene<>(i, ialleles));
		final MSeq<EnumGene<Integer>> other = alleles.map(i -> new EnumGene<>(i, ialleles));

		that.shuffle();
		other.shuffle();

		final PermutationChromosome<Integer> thatChrom1 = new PermutationChromosome<>(that.toISeq());
		Assert.assertTrue(thatChrom1.isValid(), "thatChrom1 not valid");

		final PermutationChromosome<Integer> otherChrom1 = new PermutationChromosome<>(other.toISeq());
		Assert.assertTrue(otherChrom1.isValid(), "otherChrom1 not valid");

		pmco.crossover(that, other);

		final PermutationChromosome<Integer> thatChrom2 = new PermutationChromosome<>(that.toISeq());
		Assert.assertTrue(thatChrom2.isValid(), "thatChrom2 not valid: " + thatChrom2);

		final PermutationChromosome<Integer> otherChrom2 = new PermutationChromosome<>(other.toISeq());
		Assert.assertTrue(otherChrom2.isValid(), "otherChrom2 not valid: " + otherChrom2);

		Assert.assertFalse(thatChrom1.equals(thatChrom2), "That chromosome must not be equal");
		Assert.assertFalse(otherChrom1.equals(otherChrom2), "That chromosome must not be equal");
	}

	@Test
	public void crossoverWithIllegalChromosome() {
		final UniformOderBasedCrossover<Integer, Double> pmco = new UniformOderBasedCrossover<>(1);

		final int length = 1000;
		final MSeq<Integer> alleles = MSeq.<Integer>ofLength(length).fill(Int());
		final ISeq<Integer> ialleles = alleles.toISeq();

		final MSeq<EnumGene<Integer>> that = alleles.map(i -> new EnumGene<>(i, ialleles));
		final MSeq<EnumGene<Integer>> other = alleles.map(i -> new EnumGene<>(i, ialleles));

		pmco.crossover(that, other);

	}

	@Test(dataProvider = "alterProbabilityParameters", groups = {"statistics"})
	public void alterProbability(
		final Integer ngenes,
		final Integer nchromosomes,
		final Integer npopulation,
		final Double p
	) {
		final ISeq<Phenotype<EnumGene<Double>, Double>> population =
			newPermutationDoubleGenePopulation(ngenes, nchromosomes, npopulation);

		// The alterer to test.
		final var crossover = new UniformOderBasedCrossover<Double, Double>(p);

		// Every individual is selected for recombination with probability p.
		final var distribution = DiscreteDistribution.binomial(npopulation, p);

		final var observation = Observer
			.using(new StableRandomExecutor(123456789))
			.observe(
				Sample.repeat(100, samples -> {
					final int alterations = crossover
						.alter(population, 1)
						.alterations();

					// Every recombination alters 'order' individuals.
					Assert.assertEquals(alterations%crossover.order(), 0);
					samples.accept(alterations/crossover.order());
				}),
				distribution.partition()
			);

		// The small p-value accounts for the number of tested parameters.
		assertThat(observation)
			.usingHypothesisTester(new PearsonsChiSquared(0.001))
			.follows(distribution);
	}

	@DataProvider(name = "alterProbabilityParameters")
	public Object[][] alterProbabilityParameters() {
		return TestUtils.alterProbabilityParameters();
	}

}
