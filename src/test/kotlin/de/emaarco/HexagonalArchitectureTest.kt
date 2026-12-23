package de.emaarco

import com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption.DoNotIncludeTests
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes
import com.tngtech.archunit.library.Architectures.layeredArchitecture
import org.junit.jupiter.api.Test

class HexagonalArchitectureTest {

    private val rootPackage = "de.emaarco.example"

    private val productionClasses = ClassFileImporter()
        .withImportOption(DoNotIncludeTests())
        .importPackages(rootPackage)

    @Test
    fun `dependencies between layers point inward`() {
        layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .layer("Domain").definedBy("$rootPackage.domain..")
            .layer("In-Ports").definedBy("$rootPackage.application.port.inbound..")
            .layer("Out-Ports").definedBy("$rootPackage.application.port.outbound..")
            .layer("Services").definedBy("$rootPackage.application.service..")
            .layer("In-Adapters").definedBy("$rootPackage.adapter.inbound..")
            .layer("Out-Adapters").definedBy("$rootPackage.adapter.outbound..")
            .whereLayer("Domain").mayNotAccessAnyLayer()
            .whereLayer("In-Ports").mayOnlyBeAccessedByLayers("Services", "In-Adapters")
            .whereLayer("Out-Ports").mayOnlyBeAccessedByLayers("Services", "Out-Adapters")
            .whereLayer("Services").mayNotBeAccessedByAnyLayer()
            .whereLayer("In-Adapters").mayNotBeAccessedByAnyLayer()
            .whereLayer("Out-Adapters").mayNotBeAccessedByAnyLayer()
            .withOptionalLayers(false)
            .ensureAllClassesAreContainedInArchitecture()
            .check(productionClasses)
    }

    @Test
    fun `domain is technology neutral`() {
        classes()
            .that().resideInAPackage("$rootPackage.domain..")
            .should().onlyDependOnClassesThat()
            .resideInAnyPackage("$rootPackage.domain..", "java..", "kotlin..", "org.jetbrains.annotations..")
            .allowEmptyShould(false)
            .check(productionClasses)
    }

    @Test
    fun `ports are interfaces`() {
        classes()
            .that().resideInAPackage("$rootPackage.application.port..")
            .and().areTopLevelClasses()
            .should().beInterfaces()
            .allowEmptyShould(false)
            .check(productionClasses)
    }

    @Test
    fun `services implement a use case`() {
        classes()
            .that().resideInAPackage("$rootPackage.application.service..")
            .and().areTopLevelClasses()
            .should().implement(resideInAPackage("$rootPackage.application.port.inbound.."))
            .allowEmptyShould(false)
            .check(productionClasses)
    }

    @Test
    fun `outbound adapters implement an outbound port`() {
        classes()
            .that().resideInAPackage("$rootPackage.adapter.outbound..")
            .and().areTopLevelClasses()
            .should().implement(resideInAPackage("$rootPackage.application.port.outbound.."))
            .allowEmptyShould(false)
            .check(productionClasses)
    }
}
