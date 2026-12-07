package com.kevvyh.hibi.data.university

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.roundToInt

fun previousCourseAverage(components: List<AssessmentComponent>): Double? {
    val scored = components.filter { !it.isApprovalExam && it.grade != null && it.weightPercent > 0.0 }
    val weight = scored.sumOf { it.weightPercent }
    return if (weight == 0.0) null else scored.sumOf { it.grade!! * it.weightPercent } / weight
}

fun courseFinalGrade(components: List<AssessmentComponent>): Double? {
    val previous = previousCourseAverage(components) ?: return null
    val exam = components.firstOrNull { it.isApprovalExam && it.grade != null } ?: return previous
    return previous * (100.0 - exam.weightPercent) / 100.0 + exam.grade!! * exam.weightPercent / 100.0
}

fun evaluatedPercent(components: List<AssessmentComponent>): Double =
    components.filter { it.grade != null }.sumOf { it.weightPercent }.coerceAtMost(100.0)

fun semesterWeightedAverage(subjects: List<SubjectEntity>, components: List<AssessmentComponent>): Double? {
    val grades = subjects.mapNotNull { subject ->
        val grade = courseFinalGrade(components.filter { it.subjectId == subject.id })
        grade?.let { (subject.credits?.takeIf { credit -> credit > 0.0 } ?: 1.0) to it }
    }
    val credits = grades.sumOf { it.first }
    return if (credits == 0.0) null else grades.sumOf { (credit, grade) -> credit * grade } / credits
}

fun requiredAverage(target: Double, components: List<AssessmentComponent>): Double? {
    val completed = components.filter { !it.isApprovalExam && it.grade != null }
    val usedWeight = completed.sumOf { it.weightPercent }
    val remainingWeight = (100.0 - usedWeight).coerceAtLeast(0.0)
    if (remainingWeight == 0.0) return null
    return (target * 100.0 - completed.sumOf { it.grade!! * it.weightPercent }) / remainingWeight
}

fun simulateCourseAverage(components: List<AssessmentComponent>, pendingId: String, grade: Double): Double? {
    val simulated = components.map { component ->
        if (component.id == pendingId && !component.isApprovalExam) component.copy(grade = grade) else component
    }
    return previousCourseAverage(simulated)
}

fun convertScoreToGrade(score: Double, scale: GradeScaleEntity): Double {
    val ratio = (score / scale.totalScore).coerceIn(0.0, 1.0) * 100.0
    val rawGrade = if (scale.formula == "LINEAR") {
        scale.minimumGrade + ratio / 100.0 * (scale.maximumGrade - scale.minimumGrade)
    } else if (ratio <= scale.exigencyPercent) {
        scale.minimumGrade + ratio / scale.exigencyPercent * (scale.passingGrade - scale.minimumGrade)
    } else {
        scale.passingGrade + (ratio - scale.exigencyPercent) / (100.0 - scale.exigencyPercent) * (scale.maximumGrade - scale.passingGrade)
    }
    val steps = (rawGrade / scale.increment).roundToInt()
    return (steps * scale.increment).coerceIn(scale.minimumGrade, scale.maximumGrade)
}

fun formatAcademicGrade(value: Double, decimalPlaces: Int, roundingMode: String): String {
    val mode = when (roundingMode) {
        "HALF_EVEN" -> RoundingMode.HALF_EVEN
        "DOWN" -> RoundingMode.DOWN
        else -> RoundingMode.HALF_UP
    }
    val rounded = BigDecimal.valueOf(value).setScale(decimalPlaces, mode).toDouble()
    return String.format(Locale.forLanguageTag("es-CL"), "%." + decimalPlaces + "f", rounded)
}
