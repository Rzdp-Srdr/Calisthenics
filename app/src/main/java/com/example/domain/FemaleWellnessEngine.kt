package com.example.domain

import com.example.util.DateUtils

enum class CyclePhase(
    val id: String,
    val title: String,
    val summary: String,
    val hydrationBonusMl: Int,
    val trainingGuidance: String
) {
    MENSTRUAL(
        id = "MENSTRUAL",
        title = "Menstrual Phase",
        summary = "Prioritize comfort, warm hydration, and gentle pelvic/lumbar release.",
        hydrationBonusMl = 450,
        trainingGuidance = "Keep intensity low today — try Child's Pose, Cat-Cow, and Supine Butterfly below."
    ),
    FOLLICULAR(
        id = "FOLLICULAR",
        title = "Follicular Phase",
        summary = "Rising estrogen supports sharper coordination and skill practice.",
        hydrationBonusMl = 250,
        trainingGuidance = "Great window for handstand balance drills, push-up steps, and new skills."
    ),
    OVULATORY(
        id = "OVULATORY",
        title = "Ovulatory Phase",
        summary = "Peak energy window — prioritize dynamic warm-ups and joint stability.",
        hydrationBonusMl = 350,
        trainingGuidance = "Strong energy for strength sets while keeping knee & ankle alignment crisp."
    ),
    LUTEAL(
        id = "LUTEAL",
        title = "Luteal Phase",
        summary = "Focus on steady breathing, lighter RPE sets, and extra electrolytes + water.",
        hydrationBonusMl = 400,
        trainingGuidance = "Swap max-effort sets for steady technique work and restorative stretching if fatigued."
    )
}

data class PeriodicCycleSnapshot(
    val hasLoggedStart: Boolean,
    val lastStartIso: String,
    val cycleDay: Int,
    val cycleLengthDays: Int,
    val periodLengthDays: Int,
    val daysUntilNextPeriod: Int,
    val nextPredictedPeriodIso: String,
    val phase: CyclePhase
)

data class PeriodReliefPose(
    val id: String,
    val title: String,
    val sanskritName: String,
    val durationSeconds: Int,
    val targetBenefit: String,
    val instructions: String,
    val breathCue: String
)

data class SosHelplinePreset(
    val id: String,
    val label: String,
    val number: String,
    val subtitle: String
)

object FemaleWellnessEngine {

    val helplines: List<SosHelplinePreset> = listOf(
        SosHelplinePreset("national", "National Emergency", "112", "24/7 rapid police, medical & rescue dispatch"),
        SosHelplinePreset("women_helpline", "Women Helpline", "181", "24/7 confidential women support & safety desk"),
        SosHelplinePreset("women_police", "Women Police Cell", "1091", "Direct women distress assistance helpline")
    )

    val periodReliefPoses: List<PeriodReliefPose> = listOf(
        PeriodReliefPose(
            id = "relief_childs_pose",
            title = "Child's Pose",
            sanskritName = "Balasana",
            durationSeconds = 180,
            targetBenefit = "Eases lower-back ache and gently relaxes abdominal tension.",
            instructions = "Kneel with big toes touching and knees wide. Sink hips slowly toward heels, reach hands forward, and rest your forehead on a mat or folded pillow.",
            breathCue = "Inhale 4s into your lower back, exhale 6s letting the hips melt down."
        ),
        PeriodReliefPose(
            id = "relief_cat_cow",
            title = "Cat-Cow Flow",
            sanskritName = "Marjaryasana-Bitilasana",
            durationSeconds = 120,
            targetBenefit = "Warms the lumbar spine and stimulates gentle pelvic circulation.",
            instructions = "Start on hands and knees with wrists under shoulders. Inhale to softly lift heart and tailbone (Cow); exhale to round the spine and tuck chin smoothly (Cat).",
            breathCue = "Move at the speed of slow, continuous nasal breaths."
        ),
        PeriodReliefPose(
            id = "relief_bound_angle",
            title = "Reclined Bound Angle",
            sanskritName = "Supta Baddha Konasana",
            durationSeconds = 240,
            targetBenefit = "Widely used restorative pose to open hips and soothe menstrual cramps.",
            instructions = "Lie flat on your back with cushions under each outer knee if helpful. Bring soles of feet together, place one hand on belly and one on heart, and release hip tension.",
            breathCue = "Breathe deep into the lower belly for 6 slow cycles per minute."
        ),
        PeriodReliefPose(
            id = "relief_supine_twist",
            title = "Supine Spinal Twist",
            sanskritName = "Supta Matsyendrasana",
            durationSeconds = 120,
            targetBenefit = "Decompresses tight lower-back muscles and relieves bloating.",
            instructions = "Lie on your back, draw right knee toward chest, and guide it gently across to the left side while both shoulders stay heavy on the floor. Switch halfway.",
            breathCue = "Exhale gently as you settle into each twist side."
        ),
        PeriodReliefPose(
            id = "relief_knee_chest",
            title = "Knees-to-Chest",
            sanskritName = "Apanasana",
            durationSeconds = 120,
            targetBenefit = "Soothes abdominal cramps and calms the nervous system.",
            instructions = "Lie supine, hug both knees softly toward your chest, and rock slowly side to side across your sacrum without lifting your head.",
            breathCue = "Soften shoulders and jaw while breathing steadily."
        ),
        PeriodReliefPose(
            id = "relief_legs_wall",
            title = "Legs-Up-the-Wall",
            sanskritName = "Viparita Karani",
            durationSeconds = 180,
            targetBenefit = "Improves venous circulation and relieves heavy legs & period fatigue.",
            instructions = "Scoot hips softly near a wall, rest legs vertically upward with relaxed knees, and let arms open palms-up beside you.",
            breathCue = "Close eyes and exhale slowly for 5–6 seconds per breath."
        )
    )

    fun calculateCycleSnapshot(
        periodLastStartIso: String,
        cycleLengthDaysRaw: Long,
        periodLengthDaysRaw: Long,
        todayIso: String = DateUtils.todayIso()
    ): PeriodicCycleSnapshot {
        val cycleLen = cycleLengthDaysRaw.coerceIn(20L, 45L).toInt()
        val periodLen = periodLengthDaysRaw.coerceIn(2L, 10L).toInt()
        if (periodLastStartIso.isBlank() || DateUtils.parseIso(periodLastStartIso) == null) {
            return PeriodicCycleSnapshot(
                hasLoggedStart = false,
                lastStartIso = "",
                cycleDay = 1,
                cycleLengthDays = cycleLen,
                periodLengthDays = periodLen,
                daysUntilNextPeriod = cycleLen,
                nextPredictedPeriodIso = DateUtils.addDaysIso(todayIso, cycleLen),
                phase = CyclePhase.FOLLICULAR
            )
        }
        val elapsedDays = DateUtils.daysBetween(periodLastStartIso, todayIso).coerceAtLeast(0)
        val cycleDay = (elapsedDays % cycleLen) + 1
        val daysLeft = (cycleLen - cycleDay + 1).coerceIn(0, cycleLen)
        val nextIso = DateUtils.addDaysIso(todayIso, daysLeft)

        val ovulationStart = (cycleLen - 16).coerceAtLeast(periodLen + 2)
        val ovulationEnd = (cycleLen - 12).coerceAtLeast(ovulationStart + 1)
        val phase = when {
            cycleDay <= periodLen -> CyclePhase.MENSTRUAL
            cycleDay < ovulationStart -> CyclePhase.FOLLICULAR
            cycleDay <= ovulationEnd -> CyclePhase.OVULATORY
            else -> CyclePhase.LUTEAL
        }
        return PeriodicCycleSnapshot(
            hasLoggedStart = true,
            lastStartIso = periodLastStartIso,
            cycleDay = cycleDay,
            cycleLengthDays = cycleLen,
            periodLengthDays = periodLen,
            daysUntilNextPeriod = daysLeft,
            nextPredictedPeriodIso = nextIso,
            phase = phase
        )
    }
}
