// androidx.annotation:annotation-experimental is Android-only; these are its two annotations.
package androidx.annotation

import kotlin.reflect.KClass

@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.ANNOTATION_CLASS)
annotation class RequiresOptIn(val level: Level = Level.ERROR) {
    enum class Level { WARNING, ERROR }
}

@Retention(AnnotationRetention.BINARY)
@Target(
    AnnotationTarget.CLASS, AnnotationTarget.PROPERTY, AnnotationTarget.LOCAL_VARIABLE, AnnotationTarget.VALUE_PARAMETER,
    AnnotationTarget.CONSTRUCTOR, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY_GETTER, AnnotationTarget.PROPERTY_SETTER,
    AnnotationTarget.FILE, AnnotationTarget.TYPEALIAS, AnnotationTarget.FIELD,
)
annotation class OptIn(vararg val markerClass: KClass<out Annotation>)
