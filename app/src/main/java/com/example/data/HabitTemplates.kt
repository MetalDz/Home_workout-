package com.example.data

data class HabitTemplate(
    val title: String,
    val category: HabitCategory,
    val targetCount: Int,
    val unit: String,
    val note: String
)

data class FoodPreset(
    val title: String,
    val category: MealCategory,
    val calories: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int
)

object HabitAndFoodTemplates {
    val starterHabits = listOf(
        HabitTemplate(
            title = "Drink Water",
            category = HabitCategory.HYDRATION,
            targetCount = 8,
            unit = "glasses",
            note = "Sip a glass right after waking and before meals."
        ),
        HabitTemplate(
            title = "Walk Daily Steps",
            category = HabitCategory.MOVEMENT,
            targetCount = 8000,
            unit = "steps",
            note = "Take a brisk 10-minute walk after lunch or dinner."
        ),
        HabitTemplate(
            title = "Sleep 7+ Hours",
            category = HabitCategory.SLEEP,
            targetCount = 1,
            unit = "night",
            note = "Dim screens 30 minutes before bed."
        ),
        HabitTemplate(
            title = "Mindful Breathing",
            category = HabitCategory.MINDFULNESS,
            targetCount = 5,
            unit = "min",
            note = "Inhale 4 seconds, hold 4, exhale 6."
        ),
        HabitTemplate(
            title = "Zero Added Sugar",
            category = HabitCategory.NUTRITION,
            targetCount = 1,
            unit = "day",
            note = "Choose whole fruit or nuts when cravings hit."
        ),
        HabitTemplate(
            title = "Post-Workout Stretch",
            category = HabitCategory.MOVEMENT,
            targetCount = 10,
            unit = "min",
            note = "Release hips, hamstrings, and upper back."
        )
    )

    val quickFoods = listOf(
        FoodPreset("Greek Yogurt Berry Bowl", MealCategory.BREAKFAST, 340, 24, 38, 10),
        FoodPreset("Avocado Egg Toast", MealCategory.BREAKFAST, 420, 18, 34, 24),
        FoodPreset("Protein Oats & Banana", MealCategory.BREAKFAST, 390, 26, 52, 8),
        FoodPreset("Grilled Chicken Salad", MealCategory.LUNCH, 480, 42, 22, 24),
        FoodPreset("Salmon Quinoa Bowl", MealCategory.DINNER, 610, 38, 48, 28),
        FoodPreset("Turkey Whole Wheat Wrap", MealCategory.LUNCH, 440, 32, 42, 15),
        FoodPreset("Stir-Fry Tofu & Rice", MealCategory.DINNER, 520, 26, 62, 18),
        FoodPreset("Apple & Almond Butter", MealCategory.SNACK, 210, 5, 25, 11),
        FoodPreset("Mixed Nuts Handful", MealCategory.SNACK, 180, 6, 8, 15),
        FoodPreset("Berry Protein Smoothie", MealCategory.SNACK, 260, 25, 28, 5)
    )

    val quickBurnActivities = listOf(
        FoodPreset("Brisk Walk (30 min)", MealCategory.ACTIVITY, 160, 0, 0, 0),
        FoodPreset("Easy Jog (20 min)", MealCategory.ACTIVITY, 220, 0, 0, 0),
        FoodPreset("Cycling (30 min)", MealCategory.ACTIVITY, 270, 0, 0, 0),
        FoodPreset("Jump Rope (15 min)", MealCategory.ACTIVITY, 195, 0, 0, 0)
    )
}
