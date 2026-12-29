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

import static java.util.Objects.requireNonNull;

import java.util.Arrays;

import io.jenetics.distassert.observation.Histogram.Partition;
import io.jenetics.distassert.observation.Interval;

/**
 * Distribution of a discrete random variable with the possible values
 * <em>0, 1, ..., {@link #max()}</em>. It is typically used for testing counts.
 * {@snippet lang="java":
 * final var distribution = DiscreteDistribution.binomial(150, 0.15);
 * final var observation = Observer
 *     .using(new StableRandomExecutor(seed))
 *     .observe(sample, distribution.partition());
 *
 * assertThat(observation).follows(distribution);
 * }
 *
 * @apiNote
 * The {@link #cdf()} is a step function, which jumps at the integer values, and
 * the intervals of a histogram don't contain its upper bound. The borders of
 * the histogram buckets must therefore not be integers. Use the
 * {@link #partition()} of the distribution, which has one bucket for every
 * possible value, for creating the histogram.
 *
 * @see EmpiricalDistribution
 *
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 * @version 9.2
 * @since 9.2
 */
public final class DiscreteDistribution implements Distribution {

	private final double[] probabilities;
	private final double[] cumulative;

	private DiscreteDistribution(final double[] probabilities) {
		this.probabilities = requireNonNull(probabilities);

		cumulative = new double[probabilities.length];
		double sum = 0;
		for (int i = 0; i < probabilities.length; ++i) {
			sum += probabilities[i];
			cumulative[i] = Math.min(sum, 1.0);
		}
		cumulative[cumulative.length - 1] = 1.0;
	}

	/**
	 * Return the maximal possible value of the random variable.
	 *
	 * @return the maximal possible value
	 */
	public int max() {
		return probabilities.length - 1;
	}

	/**
	 * Return the probabilities of the values <em>0, 1, ..., {@link #max()}</em>.
	 *
	 * @return the probabilities of the possible values
	 */
	public double[] probabilities() {
		return probabilities.clone();
	}

	/**
	 * Return the partition with one interval, {@code [k - 0.5, k + 0.5)}, for
	 * every possible value {@code k}.
	 *
	 * @return the partition of the possible values
	 */
	public Partition partition() {
		return Partition.of(domain(), probabilities.length);
	}

	/**
	 * Return the domain of the distribution, {@code [-0.5, max + 0.5)}.
	 *
	 * @return the distribution domain
	 */
	@Override
	public Interval domain() {
		return new Interval(-0.5, max() + 0.5);
	}

	/**
	 * Return the <em>probability mass function</em>, since a discrete
	 * distribution has no density. The function returns zero for non-integer
	 * values.
	 *
	 * @return the probability mass function
	 */
	@Override
	public Pdf pdf() {
		return x -> x >= 0 && x <= max() && x == Math.rint(x)
			? probabilities[(int)x]
			: 0.0;
	}

	/**
	 * Return the CDF, {@code P(X <= x)}, of the distribution.
	 *
	 * @return the cumulative distribution function
	 */
	@Override
	public Cdf cdf() {
		return x -> {
			if (x < 0) {
				return 0.0;
			} else if (x >= max()) {
				return 1.0;
			} else {
				return cumulative[(int)x];
			}
		};
	}

	/**
	 * Return the inverse CDF, which is the smallest possible value {@code k}
	 * with {@code P(X <= k) >= p}.
	 *
	 * @return the inverse CDF function
	 */
	@Override
	public InverseCdf icdf() {
		return p -> {
			if (!(p >= 0 && p <= 1)) {
				throw new IllegalArgumentException(
					"The probability value must be in the range [0, 1], but was: " + p
				);
			}

			int k = 0;
			while (cumulative[k] < p) {
				++k;
			}
			return k;
		};
	}

	@Override
	public int hashCode() {
		return Arrays.hashCode(probabilities);
	}

	@Override
	public boolean equals(final Object obj) {
		return obj instanceof DiscreteDistribution other &&
			Arrays.equals(probabilities, other.probabilities);
	}

	@Override
	public String toString() {
		double mean = 0;
		for (int i = 0; i < probabilities.length; ++i) {
			mean += i*probabilities[i];
		}
		return "DiscreteDistribution[max=%d, mean=%s]".formatted(max(), mean);
	}

	/**
	 * Create a new discrete distribution, where {@code weights[k]} is
	 * proportional to the probability of the value {@code k}.
	 *
	 * @param weights the weights of the values <em>0, 1, ...</em>. They are
	 *        normalized and don't have to sum up to one.
	 * @return a new discrete distribution
	 * @throws IllegalArgumentException if there are no weights, a weight is
	 *         negative or not finite, or the sum of the weights is not positive
	 *         and finite
	 */
	public static DiscreteDistribution of(final double... weights) {
		double sum = 0;
		for (var weight : weights) {
			if (!Double.isFinite(weight) || weight < 0) {
				throw new IllegalArgumentException(
					"Weights must be finite and non-negative, but got: " + weight
				);
			}
			sum += weight;
		}
		if (!Double.isFinite(sum) || sum <= 0) {
			throw new IllegalArgumentException(
				"The sum of the weights must be positive and finite, but was: " + sum
			);
		}

		final var probabilities = new double[weights.length];
		for (int i = 0; i < weights.length; ++i) {
			probabilities[i] = weights[i]/sum;
		}
		return new DiscreteDistribution(probabilities);
	}

	/**
	 * Create a new <a href="https://en.wikipedia.org/wiki/Binomial_distribution">
	 * binomial distribution</a>; the number of successes in {@code n}
	 * independent trials.
	 *
	 * @param n the number of trials
	 * @param p the success probability of each trial
	 * @return a new binomial distribution
	 * @throws IllegalArgumentException if {@code n} is negative or {@code p} is
	 *         not within the range {@code [0, 1]}
	 */
	public static DiscreteDistribution binomial(final int n, final double p) {
		if (n < 0 || n == Integer.MAX_VALUE) {
			throw new IllegalArgumentException(
				"Invalid number of trials: " + n
			);
		}
		if (!(p >= 0 && p <= 1)) {
			throw new IllegalArgumentException(
				"The success probability must be in the range [0, 1], but was: " + p
			);
		}

		// Starting at the most likely value, instead of zero, since (1 - p)^n
		// is not representable for big n.
		final int mode = (int)Math.min((n + 1.0)*p, n);
		final var weights = new double[n + 1];
		weights[mode] = 1;
		for (int k = mode; k < n; ++k) {
			weights[k + 1] = weights[k]*(n - k)/(k + 1.0)*(p/(1 - p));
		}
		for (int k = mode; k > 0; --k) {
			weights[k - 1] = weights[k]*k/(n - k + 1.0)*((1 - p)/p);
		}

		return of(weights);
	}

}
