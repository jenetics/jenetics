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
 * This module extends the <em>Jenetics</em> base module with non-standard
 * genetic operators and data types.
 * <p>
 * It contains tree data structures, tree-based genes and chromosomes, a tree
 * rewriting system and evolution engines, which can be concatenated. It also
 * contains classes for solving multi-objective optimization problems
 * ({@link io.jenetics.ext.moea MOEA}) and for doing Grammatical Evolution
 * ({@link io.jenetics.ext.grammar GE}).
 *
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 * @since 7.0
 */
@SuppressWarnings("module")
module io.jenetics.ext {
	requires transitive io.jenetics.base;

	exports io.jenetics.ext;
	exports io.jenetics.ext.engine;
	exports io.jenetics.ext.grammar;
	exports io.jenetics.ext.moea;
	exports io.jenetics.ext.rewriting;
	exports io.jenetics.ext.util;

	exports io.jenetics.ext.internal.parser to io.jenetics.prog;
	exports io.jenetics.ext.internal.util to io.jenetics.prog;
}
