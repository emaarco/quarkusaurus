package de.emaarco.architecture

import com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage
import com.tngtech.archunit.core.importer.ClassFileImporter
import com.tngtech.archunit.core.importer.ImportOption.DoNotIncludeTests
import com.tngtech.archunit.lang.syntax.ArchRuleDefinition
import com.tngtech.archunit.library.Architectures
import de.emaarco.architecture.condition.InterfaceImplementationConditions
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
abstract class HexagonalArchitectureTest(
    val rootPackage: String,
) {

    private val productionClasses =
        ClassFileImporter()
            .withImportOption(DoNotIncludeTests())
            .importPackages(rootPackage)

    @Test
    fun `hexagonal architecture should be respected`() {
        Architectures
            .layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .layer("Domain")
            .definedBy("$rootPackage.domain..")
            .layer("In-Ports")
            .definedBy("$rootPackage.application.port.inbound..")
            .layer("Out-Ports")
            .definedBy("$rootPackage.application.port.outbound..")
            .layer("In-Adapters")
            .definedBy("$rootPackage.adapter.inbound..")
            .layer("Out-Adapters")
            .definedBy("$rootPackage.adapter.outbound..")
            .layer("Application")
            .definedBy("$rootPackage.application.service..")
            .whereLayer("In-Ports")
            .mayOnlyBeAccessedByLayers("Application", "In-Adapters")
            .whereLayer("Out-Ports")
            .mayOnlyBeAccessedByLayers("Application", "Out-Adapters")
            .whereLayer("In-Adapters")
            .mayNotBeAccessedByAnyLayer()
            .whereLayer("Out-Adapters")
            .mayNotBeAccessedByAnyLayer()
            .whereLayer("Application")
            .mayNotBeAccessedByAnyLayer()
            .whereLayer("Domain")
            .mayNotAccessAnyLayer()
            .withOptionalLayers(false)
            .ensureAllClassesAreContainedInArchitecture()
            .because("dependencies point inward: reach another layer only through its port, and keep the domain free of every other layer")
            .check(productionClasses)
    }

    @Nested
    inner class DomainTests {

        @Test
        fun `domain layer is technology neutral`() {
            ArchRuleDefinition
                .classes()
                .that()
                .resideInAPackage("$rootPackage.domain..")
                .should()
                .onlyDependOnClassesThat()
                .resideInAnyPackage("$rootPackage.domain..", *DOMAIN_ALLOWED_PACKAGES)
                .because("the domain stays free of frameworks: keep framework and infrastructure types in an adapter and map them to domain types there")
                .allowEmptyShould(false)
                .check(productionClasses)
        }
    }

    @Nested
    inner class GeneralPortTests {

        @Test
        fun `application ports should be interfaces`() {
            ArchRuleDefinition
                .classes()
                .that()
                .resideInAPackage("$rootPackage.application.port..")
                .and()
                .areTopLevelClasses()
                .should()
                .beInterfaces()
                .because("ports are interfaces: implement an inbound port in a service and an outbound port in an adapter")
                .allowEmptyShould(false)
                .check(productionClasses)
        }
    }

    @Nested
    inner class ApplicationTests {

        @Test
        fun `application service should implement exactly one use-case`() {
            ArchRuleDefinition
                .classes()
                .that()
                .resideInAPackage("$rootPackage.application.service..")
                .and()
                .areTopLevelClasses()
                .should(InterfaceImplementationConditions.implementExactlyOneInterfaceFrom("$rootPackage.application.port.inbound"))
                .because("an application service implements exactly one inbound port: split a service that implements several, or add the UseCase it implements")
                .allowEmptyShould(false)
                .check(productionClasses)
        }
    }

    @Nested
    inner class AdapterTests {

        @Test
        fun `out adapters should implement an out port`() {
            ArchRuleDefinition
                .classes()
                .that()
                .resideInAPackage("$rootPackage.adapter.outbound..")
                .and()
                .areTopLevelClasses()
                .should()
                .implement(resideInAPackage("$rootPackage.application.port.outbound.."))
                .because("outbound adapters are driven: the application reaches them only through the outbound port they implement")
                .allowEmptyShould(false)
                .check(productionClasses)
        }
    }

    private companion object {

        val DOMAIN_ALLOWED_PACKAGES =
            arrayOf(
                "java..",
                "kotlin..",
                "org.jetbrains..",
                "", // allows the usage of primitive types
            )
    }
}
