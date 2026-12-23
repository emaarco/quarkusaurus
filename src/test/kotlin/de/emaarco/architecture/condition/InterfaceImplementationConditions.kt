package de.emaarco.architecture.condition

import com.tngtech.archunit.core.domain.JavaClass
import com.tngtech.archunit.core.domain.JavaType
import com.tngtech.archunit.lang.ArchCondition
import com.tngtech.archunit.lang.ConditionEvents
import com.tngtech.archunit.lang.SimpleConditionEvent

object InterfaceImplementationConditions {

    fun implementExactlyOneInterfaceFrom(packagePattern: String): ArchCondition<JavaClass> =
        object : ArchCondition<JavaClass>("implement exactly one interface from $packagePattern") {
            override fun check(item: JavaClass, events: ConditionEvents) {
                val implementedInterfaces = item.interfaces.count { it.isLocatedInPackage(packagePattern) }
                if (implementedInterfaces != 1) {
                    val error = "${item.simpleName} should implement exactly one interface, but implements '$implementedInterfaces'"
                    events.add(SimpleConditionEvent.violated(item, error))
                }
            }
        }

    private fun JavaType.isLocatedInPackage(packagePattern: String): Boolean =
        toErasure().packageName.contains(packagePattern)
}
