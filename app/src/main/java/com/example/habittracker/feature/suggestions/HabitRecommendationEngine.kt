package com.example.habittracker.feature.suggestions

data class SuggestedHabit(
    val title: String,
    val category: String,
    val targetValue: Int = 0,
    val unit: String = "",
    val timeOfDay: String = "ANYTIME",
    val reminderTime: String = "",
    val reason: String = "",
    val icon: String = "spa"
)

data class RecommendationParams(
    val heightCm: Float?,
    val weightKg: Float?,
    val age: Int?,
    val gender: String,          // "Male", "Female", "Other", ""
    val chronicDiseases: List<String>,
    val location: String,
    val drinksAlcohol: Boolean,
    val smokes: Boolean,
    val medicationTime: String
)

object HabitRecommendationEngine {

    fun computeBmi(heightCm: Float, weightKg: Float): Float {
        if (heightCm <= 0) return 0f
        val heightM = heightCm / 100f
        return weightKg / (heightM * heightM)
    }

    fun bmiCategory(bmi: Float): String = when {
        bmi <= 0   -> "Unknown"
        bmi < 18.5 -> "Underweight"
        bmi < 25.0 -> "Normal"
        bmi < 30.0 -> "Overweight"
        else       -> "Obese"
    }

    fun generate(params: RecommendationParams): List<SuggestedHabit> {
        val habits = mutableListOf<SuggestedHabit>()
        val diseases = params.chronicDiseases.map { it.lowercase().trim() }
        val hasDisease = diseases.isNotEmpty() && !diseases.all { it == "none" || it.isBlank() }
        val bmi = if (params.heightCm != null && params.weightKg != null && params.heightCm > 0)
            computeBmi(params.heightCm, params.weightKg) else null
        val age = params.age
        val isFemale = params.gender.equals("Female", ignoreCase = true)
        val isMale   = params.gender.equals("Male", ignoreCase = true)

        // ── 1. Medication (highest priority) ──────────────────────────────
        if (params.medicationTime.isNotBlank() && hasDisease) {
            habits += SuggestedHabit(
                title = "Take Medication",
                category = "Health",
                targetValue = 1, unit = "dose",
                timeOfDay = timeSlotFromClock(params.medicationTime),
                reminderTime = params.medicationTime,
                reason = "Consistent medication timing improves treatment effectiveness.",
                icon = "medication"
            )
        }

        // ── 2. Disease-specific ────────────────────────────────────────────
        if (diseases.any { it.contains("diabetes") }) {
            habits += SuggestedHabit(
                title = "Check Blood Sugar",
                category = "Health",
                targetValue = 1, unit = "reading",
                timeOfDay = "MORNING", reminderTime = "07:30",
                reason = "Daily monitoring keeps blood glucose in a safe range.",
                icon = "health"
            )
            habits += SuggestedHabit(
                title = "No Sugary Drinks Today",
                category = "Nutrition",
                timeOfDay = "ANYTIME",
                reason = "Cutting liquid sugar dramatically reduces glucose spikes.",
                icon = "nutrition"
            )
        }

        if (diseases.any { it.contains("hypertension") || it.contains("blood pressure") }) {
            habits += SuggestedHabit(
                title = "Low-Sodium Meal",
                category = "Nutrition",
                targetValue = 1, unit = "meal", timeOfDay = "ANYTIME",
                reason = "Reducing sodium is one of the most effective lifestyle changes for hypertension.",
                icon = "nutrition"
            )
            habits += SuggestedHabit(
                title = "Evening Breathing Exercise",
                category = "Mindfulness",
                targetValue = 5, unit = "minutes",
                timeOfDay = "EVENING", reminderTime = "20:00",
                reason = "Deep breathing lowers cortisol and blood pressure.",
                icon = "breathe"
            )
        }

        if (diseases.any { it.contains("asthma") }) {
            habits += SuggestedHabit(
                title = "Diaphragmatic Breathing",
                category = "Health",
                targetValue = 10, unit = "minutes",
                timeOfDay = "MORNING", reminderTime = "08:00",
                reason = "Controlled breathing builds lung capacity and reduces asthma episodes.",
                icon = "breathe"
            )
        }

        if (diseases.any { it.contains("heart") || it.contains("cardiac") }) {
            habits += SuggestedHabit(
                title = "Heart-Healthy Walk",
                category = "Fitness",
                targetValue = 20, unit = "minutes",
                timeOfDay = "MORNING", reminderTime = "07:00",
                reason = "Moderate daily walking strengthens the heart muscle.",
                icon = "walk"
            )
        }

        // ── 3. BMI-based ──────────────────────────────────────────────────
        when {
            bmi != null && bmi < 18.5 -> {
                habits += SuggestedHabit(
                    title = "Eat 3 Nutritious Meals",
                    category = "Nutrition",
                    targetValue = 3, unit = "meals", timeOfDay = "ANYTIME",
                    reason = "Regular caloric intake supports healthy weight gain (BMI: underweight).",
                    icon = "nutrition"
                )
                habits += SuggestedHabit(
                    title = "Protein-Rich Snack",
                    category = "Nutrition",
                    targetValue = 1, unit = "snack",
                    timeOfDay = "AFTERNOON", reminderTime = "15:00",
                    reason = "Protein helps build muscle mass and raise body weight healthily.",
                    icon = "nutrition"
                )
            }
            bmi != null && bmi >= 30.0 -> {
                habits += SuggestedHabit(
                    title = "Brisk Morning Walk",
                    category = "Fitness",
                    targetValue = 30, unit = "minutes",
                    timeOfDay = "MORNING", reminderTime = "07:00",
                    reason = "Daily walking is the safest entry point for weight reduction (BMI: obese).",
                    icon = "walk"
                )
                habits += SuggestedHabit(
                    title = "Replace 1 Processed Snack",
                    category = "Nutrition",
                    targetValue = 1, unit = "swap", timeOfDay = "AFTERNOON",
                    reason = "One healthy swap per day creates sustainable calorie reduction.",
                    icon = "nutrition"
                )
            }
            bmi != null && bmi >= 25.0 -> {
                habits += SuggestedHabit(
                    title = "30-Minute Daily Walk",
                    category = "Fitness",
                    targetValue = 30, unit = "minutes",
                    timeOfDay = "MORNING", reminderTime = "07:00",
                    reason = "Regular moderate exercise helps manage weight (BMI: overweight).",
                    icon = "walk"
                )
            }
            else -> {
                habits += SuggestedHabit(
                    title = "20-Minute Light Exercise",
                    category = "Fitness",
                    targetValue = 20, unit = "minutes",
                    timeOfDay = "MORNING", reminderTime = "07:00",
                    reason = "Maintaining activity preserves your healthy weight and energy.",
                    icon = "fitness"
                )
            }
        }

        // ── 4. Age-based ──────────────────────────────────────────────────
        if (age != null) {
            when {
                age < 25 -> {
                    habits += SuggestedHabit(
                        title = "Study / Learn Something New",
                        category = "Learning",
                        targetValue = 30, unit = "minutes",
                        timeOfDay = "EVENING", reminderTime = "20:00",
                        reason = "Young adulthood is peak neuroplasticity — ideal for building knowledge habits.",
                        icon = "book"
                    )
                    habits += SuggestedHabit(
                        title = "Sleep by 10:30 PM",
                        category = "Sleep",
                        timeOfDay = "EVENING", reminderTime = "22:30",
                        reason = "Quality sleep is critical for growth hormone release in your 20s.",
                        icon = "sleep"
                    )
                }
                age in 25..40 -> {
                    habits += SuggestedHabit(
                        title = "10-Minute Stress Relief",
                        category = "Mindfulness",
                        targetValue = 10, unit = "minutes",
                        timeOfDay = "EVENING", reminderTime = "19:30",
                        reason = "Chronic stress peaks in your 30s — a daily decompression habit is protective.",
                        icon = "mindfulness"
                    )
                }
                age in 41..55 -> {
                    habits += SuggestedHabit(
                        title = "Joint Mobility Stretch",
                        category = "Fitness",
                        targetValue = 10, unit = "minutes",
                        timeOfDay = "MORNING", reminderTime = "07:30",
                        reason = "Cartilage thins with age — daily mobility work prevents stiffness.",
                        icon = "yoga"
                    )
                }
                age > 55 -> {
                    habits += SuggestedHabit(
                        title = "Balance & Strength Exercise",
                        category = "Fitness",
                        targetValue = 15, unit = "minutes",
                        timeOfDay = "MORNING", reminderTime = "08:00",
                        reason = "Resistance and balance training prevents falls and bone loss after 55.",
                        icon = "fitness"
                    )
                    habits += SuggestedHabit(
                        title = "Social Connection",
                        category = "Wellness",
                        targetValue = 1, unit = "interaction",
                        timeOfDay = "AFTERNOON",
                        reason = "Social engagement is the #1 predictor of healthy ageing.",
                        icon = "wellness"
                    )
                }
            }
        }

        // ── 5. Gender-specific ────────────────────────────────────────────
        if (isFemale) {
            habits += SuggestedHabit(
                title = "Iron-Rich Food",
                category = "Nutrition",
                targetValue = 1, unit = "serving", timeOfDay = "ANYTIME",
                reason = "Women have higher iron requirements — one iron-rich meal per day helps prevent anaemia.",
                icon = "nutrition"
            )
        }
        if (isMale && (age == null || age >= 30)) {
            habits += SuggestedHabit(
                title = "Strength Training",
                category = "Fitness",
                targetValue = 3, unit = "sets",
                timeOfDay = "MORNING", reminderTime = "07:00",
                reason = "Men lose ~1% muscle mass per year after 30 — resistance training reverses this.",
                icon = "fitness"
            )
        }

        // ── 6. Lifestyle ──────────────────────────────────────────────────
        if (params.smokes) {
            habits += SuggestedHabit(
                title = "Deep Breathing Instead of Smoking",
                category = "Wellness",
                targetValue = 5, unit = "minutes", timeOfDay = "ANYTIME",
                reason = "Replaces the oral habit and relieves craving with oxygenation.",
                icon = "breathe"
            )
        }
        if (params.drinksAlcohol) {
            habits += SuggestedHabit(
                title = "Alcohol-Free Day",
                category = "Wellness",
                targetValue = 1, unit = "day", timeOfDay = "ANYTIME",
                reason = "Scheduled alcohol-free days reduce liver stress and improve sleep quality.",
                icon = "wellness"
            )
        }

        // ── 7. Climate ────────────────────────────────────────────────────
        val loc = params.location.lowercase()
        when {
            loc.isHotClimate() -> {
                habits += SuggestedHabit(
                    title = "Drink 10 Glasses of Water",
                    category = "Hydration",
                    targetValue = 10, unit = "glasses",
                    timeOfDay = "MORNING", reminderTime = "06:30",
                    reason = "Hot climates increase sweat-based water loss significantly.",
                    icon = "water"
                )
                habits += SuggestedHabit(
                    title = "Apply Sunscreen",
                    category = "Skincare",
                    targetValue = 1, unit = "application",
                    timeOfDay = "MORNING", reminderTime = "08:00",
                    reason = "UV exposure in hot climates accelerates skin ageing and cancer risk.",
                    icon = "skincare"
                )
            }
            loc.isColdClimate() -> {
                habits += SuggestedHabit(
                    title = "Take Vitamin D",
                    category = "Health",
                    targetValue = 1, unit = "tablet",
                    timeOfDay = "MORNING", reminderTime = "09:00",
                    reason = "Cold/northern climates receive insufficient sunlight for Vitamin D synthesis.",
                    icon = "health"
                )
                habits += SuggestedHabit(
                    title = "Indoor Yoga",
                    category = "Fitness",
                    targetValue = 20, unit = "minutes",
                    timeOfDay = "MORNING", reminderTime = "07:30",
                    reason = "Keeps you active and warm when outdoor exercise isn't practical.",
                    icon = "yoga"
                )
            }
            loc.isHumidClimate() -> {
                habits += SuggestedHabit(
                    title = "Cooling Herbal Tea",
                    category = "Nutrition",
                    targetValue = 2, unit = "cups",
                    timeOfDay = "AFTERNOON", reminderTime = "14:00",
                    reason = "Certain herbal teas reduce internal heat in humid conditions.",
                    icon = "nutrition"
                )
            }
        }

        // ── 8. Universal fillers ──────────────────────────────────────────
        if (habits.none { it.category == "Hydration" }) {
            habits += SuggestedHabit(
                title = "Drink 8 Glasses of Water",
                category = "Hydration",
                targetValue = 8, unit = "glasses",
                timeOfDay = "MORNING", reminderTime = "08:00",
                reason = "Adequate hydration supports all bodily functions.",
                icon = "water"
            )
        }

        if (habits.none { it.category == "Mindfulness" }) {
            habits += SuggestedHabit(
                title = "10-Minute Meditation",
                category = "Mindfulness",
                targetValue = 10, unit = "minutes",
                timeOfDay = "MORNING", reminderTime = "07:00",
                reason = "Daily meditation reduces stress, improves focus and emotional resilience.",
                icon = "mindfulness"
            )
        }

        if (habits.none { it.category == "Sleep" }) {
            habits += SuggestedHabit(
                title = "No Screen 30 Min Before Bed",
                category = "Sleep",
                timeOfDay = "EVENING", reminderTime = "22:00",
                reason = "Reducing blue light before sleep improves melatonin production.",
                icon = "sleep"
            )
        }

        return habits.take(8)
    }

    private fun timeSlotFromClock(hhmm: String): String {
        val hour = hhmm.split(":").firstOrNull()?.toIntOrNull() ?: 12
        return when (hour) {
            in 5..11  -> "MORNING"
            in 12..16 -> "AFTERNOON"
            in 17..22 -> "EVENING"
            else      -> "ANYTIME"
        }
    }

    private fun String.isHotClimate(): Boolean =
        contains("hot") || contains("tropical") || contains("desert") ||
        contains("dubai") || contains("delhi") || contains("mumbai") ||
        contains("chennai") || contains("bangalore") || contains("hyderabad") ||
        contains("cairo") || contains("riyadh") || contains("doha") ||
        contains("karachi") || contains("bangkok") || contains("singapore")

    private fun String.isColdClimate(): Boolean =
        contains("cold") || contains("winter") || contains("snow") ||
        contains("arctic") || contains("nordic") || contains("canada") ||
        contains("alaska") || contains("siberia") || contains("norway") ||
        contains("sweden") || contains("finland") || contains("iceland") ||
        contains("moscow") || contains("toronto") || contains("montreal")

    private fun String.isHumidClimate(): Boolean =
        contains("humid") || contains("coastal") || contains("beach") ||
        contains("rainforest") || contains("kerala") || contains("goa") ||
        contains("miami") || contains("houston") || contains("new orleans")
}
