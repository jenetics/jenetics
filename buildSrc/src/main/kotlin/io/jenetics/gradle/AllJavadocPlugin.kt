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
package io.jenetics.gradle

import io.jenetics.gradle.Constants.SNIPPET_DIR
import io.jenetics.gradle.dsl.allJava
import io.jenetics.gradle.dsl.compileClasspath
import io.jenetics.gradle.dsl.isModule
import io.jenetics.gradle.dsl.main
import io.jenetics.gradle.dsl.moduleName
import io.jenetics.gradle.dsl.snippetPathString
import io.jenetics.gradle.dsl.sourceSets
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.attributes.LibraryElements
import org.gradle.api.attributes.Usage
import org.gradle.api.file.FileCollection
import org.gradle.api.plugins.JavaPlugin
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.tasks.javadoc.Javadoc
import org.gradle.api.tasks.util.PatternFilterable
import org.gradle.external.javadoc.StandardJavadocDocletOptions
import org.gradle.kotlin.dsl.create
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.withType
import org.gradle.language.base.plugins.LifecycleBasePlugin

/**
 * Plugin which configures the {@code javadoc} task and adds an {@code alljavadoc}
 * tasks, which creates a combined Javadoc for all modules.
 *
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 * @since 8.1
 * @version 8.1
 */
interface AllJavadocExtension {

    /**
     * The names of the modules which are used for the Javadoc HTML page.
     */
    val modules: ListProperty<String>

	/**
	 * File filter for the Java files, which will be part of the generated
	 * Javadoc.
	 */
	val files: Property<(PatternFilterable) -> Unit>

	/**
	 * Configuration function for the standard Javadoc doclet.
	 */
	val options: Property<(StandardJavadocDocletOptions) -> Unit>

}

/**
 * Gradle Plugin which defines and configure the native [Javadoc] task.
 *
 * @author <a href="mailto:franz.wilhelmstoetter@gmail.com">Franz Wilhelmstötter</a>
 * @since 8.1
 * @version 8.1
 */
class AllJavadocPlugin : Plugin<Project> {

    override fun apply(project: Project) {
        val extensions = project.extensions.create<AllJavadocExtension>("alljavadoc")

		project.subprojects {
			plugins.withType<JavaPlugin> {
				setupSnippets(this@subprojects)
			}
		}

		project.gradle.projectsEvaluated {
			val modules: List<Project> = extensions.modules.get()
				.map { project.project(it) }

			val modulesClasspath = modulesClasspath(project, modules)

			project.tasks.register("alljavadoc", Javadoc::class.java) {
				modularity.inferModulePath.set(true)

				source += modules.allJava.matching {
					extensions.files.orNull?.invoke(this)
				}
				classpath += modulesClasspath

				val opts = options as StandardJavadocDocletOptions

				modules.snippetPathString?.apply {
					opts.addStringOption("-snippet-path", this)
				}

				opts.addMultilineStringsOption("-module-source-path")
					.value = modules.map { "${it.moduleName}=${it.projectDir}/src/main/java" }

				// Setting the user defined values.
				extensions.options.orNull?.invoke(opts)

				setDestinationDir(project.file(
					"${project.layout.buildDirectory.asFile.get()}/docs/alljavadoc"
				))
			}

			project.subprojects {
				tasks.named("javadoc", Javadoc::class.java) {
					source = allJava.matching {
						extensions.files.orNull?.invoke(this)
					}
					classpath = compileClasspath

					modularity.inferModulePath.set(true)

					val opts = options as StandardJavadocDocletOptions
					extensions.options.orNull?.invoke(opts)

					snippetPathString?.apply {
						opts.addStringOption("-snippet-path", this)
					}

					if (isModule) {
						opts.addStringsOption("-module-source-path")
							.value = listOf("${moduleName}=${projectDir}/src/main/java")
					} else {
						// Makes the classes, which are excluded from the Javadoc,
						// available for the documented classes.
						opts.addPathOption("sourcepath")
							.value = sourceSets.main.java.srcDirs.toList()
					}

					doLast {
						val dir = if (isModule) { moduleName } else { "" }

						copy {
							from("src/main/java") {
								include("**/doc-files/*.*")
							}
							includeEmptyDirs = false
							into(destinationDir!!.resolve(dir))
						}
					}
				}
			}
		}
    }

	/**
	 * Creates the classpath of the given modules as configuration of the given
	 * project. Resolving the configurations of the modules directly, from a task
	 * of a different project, is not allowed by Gradle and fails for parallel
	 * builds.
	 */
	private fun modulesClasspath(project: Project, modules: List<Project>): FileCollection {
		project.pluginManager.apply("jvm-ecosystem")

		val dependencies = modules
			.map { project.dependencies.project(mapOf("path" to it.path)) }
			.toTypedArray()

		// The root project has the same coordinates as the 'jenetics' module. With
		// a non-detached configuration, the module would be replaced by the root
		// project and its JAR would be missing.
		return project.configurations.detachedConfiguration(*dependencies).apply {
			attributes {
				attribute(
					Usage.USAGE_ATTRIBUTE,
					project.objects.named<Usage>(Usage.JAVA_RUNTIME)
				)
				attribute(
					LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE,
					project.objects.named<LibraryElements>(LibraryElements.JAR)
				)
			}
		}
	}

	/**
	 * The external Javadoc snippets are compiled by their own task. They are not
	 * part of the main classes and the published JARs.
	 */
	private fun setupSnippets(project: Project) {
		val main = project.sourceSets.main
		val snippets = "**/$SNIPPET_DIR/**"

		main.java.exclude(snippets)

		val compileSnippets = project.tasks.register<JavaCompile>("compileSnippets") {
			description = "Compiles the external Javadoc snippets."
			group = LifecycleBasePlugin.VERIFICATION_GROUP

			source = project.files(main.java.srcDirs).asFileTree.matching {
				include("$snippets/*.java")
			}
			classpath = main.output + main.compileClasspath
			destinationDirectory.set(
				project.layout.buildDirectory.dir("classes/java/snippets")
			)

			// Otherwise, the main sources are added to the source path and
			// compiled again.
			modularity.inferModulePath.set(false)
		}

		project.tasks.named("check") { dependsOn(compileSnippets) }
	}

}
