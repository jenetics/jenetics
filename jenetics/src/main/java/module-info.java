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

/**
 * The base module of the <em>Jenetics</em> library, an Evolutionary Algorithm
 * library written in Java.
 * <p>
 * It contains the domain classes, like {@link io.jenetics.Gene},
 * {@link io.jenetics.Chromosome} and {@link io.jenetics.Genotype}, the standard
 * selectors and alterers, and the evolution {@link io.jenetics.engine.Engine}.
 * The evolution is executed as Java stream, the
 * {@link io.jenetics.engine.EvolutionStream}. This module has no dependencies
 * on other libraries.
 *
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 * @since 7.0
 */
@SuppressWarnings("module")
module io.jenetics.base {
	exports io.jenetics;
	exports io.jenetics.engine;
	exports io.jenetics.stat;
	exports io.jenetics.util;

	exports io.jenetics.internal.engine to io.jenetics.ext;
	exports io.jenetics.internal.math to
		io.jenetics.ext, io.jenetics.incubator;
	exports io.jenetics.internal.util to
		io.jenetics.ext, io.jenetics.prog, io.jenetics.incubator;
}
