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

import static java.lang.Math.sqrt;

import io.jenetics.distassert.observation.Interval;

/**
 * <a href="https://en.wikipedia.org/wiki/Triangular_distribution">Triangular
 * distribution</a>, with a density which increases linearly from {@code a} to
 * {@code c}, and decreases linearly from {@code c} to {@code b}.
 *
 * @see LinearDistribution
 *
 * @param a the start point of the triangle
 * @param c the point with the maximal density
 * @param b the end point of the triangle
 *
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 * @version 9.2
 * @since 9.2
 */
public record TriangularDistribution(double a, double c, double b)
	implements Distribution
{

	/**
	 * Create a new triangular distribution with the given points.
	 *
	 * @param a the start point of the triangle
	 * @param c the point with the maximal density
	 * @param b the end point of the triangle
	 * @throws IllegalArgumentException if one of the points is not finite or
	 *         {@code a <= c <= b} and {@code a < b} is not fulfilled
	 */
	public TriangularDistribution {
		if (!Double.isFinite(a) || !Double.isFinite(c) || !Double.isFinite(b) ||
			a >= b || c < a || c > b)
		{
			throw new IllegalArgumentException(
				"Invalid triangle: [a=%s, c=%s, b=%s].".formatted(a, c, b)
			);
		}
	}

	@Override
	public Interval domain() {
		return new Interval(a, b);
	}

	@Override
	public Pdf pdf() {
		return x -> {
			if (x < a || x > b) {
				return 0.0;
			} else if (x < c) {
				return 2*(x - a)/((b - a)*(c - a));
			} else if (x > c) {
				return 2*(b - x)/((b - a)*(b - c));
			} else {
				return 2/(b - a);
			}
		};
	}

	@Override
	public Cdf cdf() {
		return x -> {
			if (x <= a) {
				return 0.0;
			} else if (x >= b) {
				return 1.0;
			} else if (x <= c) {
				return (x - a)*(x - a)/((b - a)*(c - a));
			} else {
				return 1 - (b - x)*(b - x)/((b - a)*(b - c));
			}
		};
	}

	@Override
	public InverseCdf icdf() {
		return p -> {
			if (!(p >= 0 && p <= 1)) {
				throw new IllegalArgumentException(
					"The probability value must be in the range [0, 1], but was: " + p
				);
			}

			return p < (c - a)/(b - a)
				? a + sqrt(p*(b - a)*(c - a))
				: b - sqrt((1 - p)*(b - a)*(b - c));
		};
	}

}
