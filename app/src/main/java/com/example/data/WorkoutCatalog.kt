package com.example.data

import androidx.annotation.DrawableRes
import com.example.R

enum class DemoAnimationType {
    JUMPING_JACK,
    SQUAT,
    PUSH_UP,
    PLANK,
    LUNGE,
    MOUNTAIN_CLIMBER,
    HIGH_KNEE,
    GLUTE_BRIDGE,
    CRUNCH,
    BICYCLE_CRUNCH,
    BURPEE,
    SHOULDER_TAP,
    RUSSIAN_TWIST,
    WALL_SIT,
    STRETCH,
    CALF_RAISE,
    PIKE_PUSH_UP,
    HORSE_STANCE,
    MARTIAL_KICK,
    JAB_CROSS,
    HOLLOW_HOLD,
    ARM_CIRCLES,
    TORSO_TWIST,
    STOMACH_VACUUM,
    BREATH_FOCUS,
    DEAD_BUG,
    SUPERMAN,
    TRICEP_DIP,
    TENDON_HOLD
}

data class Exercise(
    val id: String,
    val name: String,
    val targetMuscles: String,
    val durationSeconds: Int,
    val restAfterSeconds: Int,
    val caloriesEstimate: Int,
    val repsHint: String,
    val coachingCue: String,
    val formSteps: List<String>,
    val animationType: DemoAnimationType,
    val videoSearchQuery: String
)

data class WorkoutRoutine(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val difficulty: String,
    val equipment: String,
    @DrawableRes val imageRes: Int,
    val accentTag: String,
    val exercises: List<Exercise>
) {
    val warmUpExercises: List<Exercise> by lazy {
        WorkoutCatalog.warmUpForCategory(category)
    }

    val warmUpDurationSeconds: Int by lazy {
        var total = 0
        for (ex in warmUpExercises) total += ex.durationSeconds
        total
    }

    val warmUpRestSeconds: Int by lazy {
        if (warmUpExercises.isEmpty()) 0
        else {
            var total = 0
            val lastIdx = warmUpExercises.lastIndex
            for (i in 0..lastIdx) {
                total += if (i < lastIdx) {
                    warmUpExercises[i].restAfterSeconds.coerceAtLeast(WorkoutCatalog.WARM_UP_REST_SECONDS)
                } else {
                    WorkoutCatalog.BEFORE_PRACTICE_REST_SECONDS
                }
            }
            total
        }
    }

    val finalRecoverySeconds: Int by lazy {
        val last = exercises.lastOrNull() ?: return@lazy 0
        val raw = if (last.restAfterSeconds > 0) last.restAfterSeconds else 20
        raw.coerceIn(10, WorkoutCatalog.MAX_FINAL_RECOVERY_SECONDS)
    }

    val warmUpCalories: Int by lazy {
        var total = 0
        for (ex in warmUpExercises) total += ex.caloriesEstimate
        total
    }

    val totalActiveSeconds: Int by lazy {
        var total = warmUpDurationSeconds
        for (ex in exercises) total += ex.durationSeconds
        total
    }

    val totalDurationSeconds: Int by lazy {
        var total = WorkoutCatalog.INITIAL_PREP_REST_SECONDS + warmUpDurationSeconds + warmUpRestSeconds
        val lastIdx = exercises.lastIndex
        for (i in 0..lastIdx) {
            val ex = exercises[i]
            total += ex.durationSeconds
            total += if (i < lastIdx) ex.restAfterSeconds else finalRecoverySeconds
        }
        total
    }

    val estimatedMinutes: Int by lazy {
        ((totalDurationSeconds + 59) / 60).coerceAtLeast(1)
    }

    val estimatedCalories: Int by lazy {
        var total = warmUpCalories
        for (ex in exercises) total += ex.caloriesEstimate
        total
    }
}

data class ExerciseEntry(
    val exercise: Exercise,
    val group: String,
    val category: String,
    val difficulty: String
)

data class CategoryGroup(
    val title: String,
    val categories: List<String>
)

object WorkoutCatalog {
    const val INITIAL_PREP_REST_SECONDS = 10
    const val WARM_UP_REST_SECONDS = 10
    const val BEFORE_PRACTICE_REST_SECONDS = 15
    const val MAX_FINAL_RECOVERY_SECONDS = 30

    val categoryGroups = listOf(
        CategoryGroup(
            title = "Tendon & Strength",
            categories = listOf("Tendon & Joints", "Upper Body", "Lower Body", "Core", "Back & Posture")
        ),
        CategoryGroup(
            title = "Breath & Mind",
            categories = listOf("Recovery", "Vacuum Belly", "Focus", "Mobility")
        ),
        CategoryGroup(
            title = "Athletic & Martial",
            categories = listOf("Calisthenics", "Kung Fu", "Full Body", "HIIT")
        )
    )

    val categories = listOf(
        "All",
        "Tendon & Joints",
        "Recovery",
        "Vacuum Belly",
        "Focus",
        "Core",
        "Upper Body",
        "Lower Body",
        "Back & Posture",
        "Calisthenics",
        "Kung Fu",
        "Full Body",
        "HIIT",
        "Mobility"
    )

    fun categoryGroupFor(category: String): String =
        categoryGroups.firstOrNull { category in it.categories }?.title ?: "More Training"

    val difficulties = listOf(
        "All Levels",
        "Beginner",
        "Medium",
        "Advanced"
    )

    private val jumpingJacks = Exercise(
        id = "jumping_jacks",
        name = "Jumping Jacks",
        targetMuscles = "Full Body · Cardio",
        durationSeconds = 40,
        restAfterSeconds = 20,
        caloriesEstimate = 22,
        repsHint = "Steady pace",
        coachingCue = "Land softly on the balls of your feet and reach tall overhead.",
        formSteps = listOf(
            "Start tall with feet together and arms at your sides.",
            "Jump feet wide while sweeping arms overhead.",
            "Hop softly back to center with knees relaxed."
        ),
        animationType = DemoAnimationType.JUMPING_JACK,
        videoSearchQuery = "how to do jumping jacks proper form home workout"
    )

    private val bodyweightSquats = Exercise(
        id = "bodyweight_squats",
        name = "Bodyweight Squats",
        targetMuscles = "Quads · Glutes",
        durationSeconds = 45,
        restAfterSeconds = 20,
        caloriesEstimate = 26,
        repsHint = "12–15 reps",
        coachingCue = "Keep your chest proud, sit hips back, and drive through your heels.",
        formSteps = listOf(
            "Set feet shoulder-width apart, toes slightly out.",
            "Hinge hips back and bend knees to parallel.",
            "Press through mid-foot and squeeze glutes at the top."
        ),
        animationType = DemoAnimationType.SQUAT,
        videoSearchQuery = "bodyweight squat proper form demonstration"
    )

    private val wideSumoSquat = Exercise(
        id = "wide_sumo_squat",
        name = "Sumo Squat & Pulse",
        targetMuscles = "Inner Thighs · Glutes · Quads",
        durationSeconds = 45,
        restAfterSeconds = 20,
        caloriesEstimate = 26,
        repsHint = "12 slow pulses",
        coachingCue = "Turn toes out 45 degrees, sink vertically, and press knees outward.",
        formSteps = listOf(
            "Take a wide stance with toes angled comfortably outward.",
            "Lower hips straight down keeping your torso upright.",
            "Pulse smoothly at the bottom before squeezing back up."
        ),
        animationType = DemoAnimationType.SQUAT,
        videoSearchQuery = "sumo squat pulse proper form home workout"
    )

    private val explosiveJumpSquats = Exercise(
        id = "explosive_jump_squats",
        name = "Explosive Jump Squats",
        targetMuscles = "Quads · Glutes · Power",
        durationSeconds = 35,
        restAfterSeconds = 25,
        caloriesEstimate = 32,
        repsHint = "10–12 jumps",
        coachingCue = "Drive straight up through the floor and absorb every landing softly into a squat.",
        formSteps = listOf(
            "Lower into a controlled half-squat with chest lifted.",
            "Swing arms up and leap explosively off both feet.",
            "Land quietly on mid-foot with knees bending smoothly."
        ),
        animationType = DemoAnimationType.SQUAT,
        videoSearchQuery = "jump squat proper form landing mechanics"
    )

    private val inclineOrStandardPushUps = Exercise(
        id = "push_ups",
        name = "Classic Push-Ups",
        targetMuscles = "Chest · Triceps · Core",
        durationSeconds = 40,
        restAfterSeconds = 25,
        caloriesEstimate = 24,
        repsHint = "10–14 reps",
        coachingCue = "Brace your glutes and keep elbows at a 45 degree angle.",
        formSteps = listOf(
            "Place hands slightly wider than shoulders, body in a straight line.",
            "Lower chest smoothly toward the floor with control.",
            "Exhale as you press back up without sagging hips."
        ),
        animationType = DemoAnimationType.PUSH_UP,
        videoSearchQuery = "push up proper form tutorial demonstration"
    )

    private val beginnerWallPushUps = Exercise(
        id = "beginner_wall_push_ups",
        name = "Incline / Wall Push-Ups",
        targetMuscles = "Chest · Shoulders · Arms",
        durationSeconds = 40,
        restAfterSeconds = 20,
        caloriesEstimate = 16,
        repsHint = "12–15 controlled reps",
        coachingCue = "Keep your body straight like a board and lower slowly toward a wall or sturdy table.",
        formSteps = listOf(
            "Stand an arm's length from a wall or counter, palms chest-high.",
            "Bend elbows smoothly to bring your chest near the surface.",
            "Press firmly back out without shrugging your shoulders."
        ),
        animationType = DemoAnimationType.PUSH_UP,
        videoSearchQuery = "incline wall push up beginner proper form"
    )

    private val archerPushUps = Exercise(
        id = "archer_push_ups",
        name = "Archer Push-Ups",
        targetMuscles = "Chest · Shoulders · Unilateral Strength",
        durationSeconds = 40,
        restAfterSeconds = 30,
        caloriesEstimate = 29,
        repsHint = "6 reps / side",
        coachingCue = "Shift weight over one working arm while keeping the opposite arm straight out to the side.",
        formSteps = listOf(
            "Start in a wide push-up stance with fingers angled slightly out.",
            "Lower your chest toward one hand while extending the other arm.",
            "Press powerfully back to center and alternate sides."
        ),
        animationType = DemoAnimationType.PUSH_UP,
        videoSearchQuery = "archer push up proper form calisthenics tutorial"
    )

    private val tricepFloorDips = Exercise(
        id = "tricep_floor_dips",
        name = "Bodyweight Tricep Dips",
        targetMuscles = "Triceps · Front Shoulders",
        durationSeconds = 40,
        restAfterSeconds = 20,
        caloriesEstimate = 20,
        repsHint = "12–14 reps",
        coachingCue = "Keep shoulders down away from ears and bend elbows straight back behind you.",
        formSteps = listOf(
            "Sit with hands behind hips (or on a sturdy low chair) and knees bent.",
            "Lift hips slightly and bend elbows back with smooth control.",
            "Press through your palms until arms straighten cleanly."
        ),
        animationType = DemoAnimationType.TRICEP_DIP,
        videoSearchQuery = "chair or floor tricep dips proper form"
    )

    private val forearmPlank = Exercise(
        id = "forearm_plank",
        name = "Forearm Plank Hold",
        targetMuscles = "Deep Core · Shoulders",
        durationSeconds = 45,
        restAfterSeconds = 20,
        caloriesEstimate = 18,
        repsHint = "Hold steady",
        coachingCue = "Tuck your ribs slightly, squeeze your glutes, and breathe deeply.",
        formSteps = listOf(
            "Stack elbows directly beneath your shoulders.",
            "Form one straight line from head through heels.",
            "Keep neck neutral and gaze between your hands."
        ),
        animationType = DemoAnimationType.PLANK,
        videoSearchQuery = "forearm plank proper form demonstration"
    )

    private val sidePlankHold = Exercise(
        id = "side_plank_hold",
        name = "Side Plank Hold",
        targetMuscles = "Obliques · Lateral Core · Hips",
        durationSeconds = 40,
        restAfterSeconds = 20,
        caloriesEstimate = 19,
        repsHint = "20s each side",
        coachingCue = "Lift hips high into a straight line and switch sides cleanly at halfway.",
        formSteps = listOf(
            "Prop onto one forearm with elbow directly beneath your shoulder.",
            "Stack feet or stagger them for extra balance and lift your hips.",
            "Hold crisp side tension and switch sides halfway through."
        ),
        animationType = DemoAnimationType.PLANK,
        videoSearchQuery = "side plank proper form oblique workout"
    )

    private val inchwormWalkout = Exercise(
        id = "inchworm_walkout",
        name = "Inchworm Walkouts",
        targetMuscles = "Hamstrings · Shoulders · Core",
        durationSeconds = 45,
        restAfterSeconds = 20,
        caloriesEstimate = 23,
        repsHint = "6–8 smooth reps",
        coachingCue = "Keep your core zipped tight as you walk hands out past your shoulders.",
        formSteps = listOf(
            "Hinge forward from hips and place palms flat near your feet.",
            "Walk hands forward steadily into a strong high plank.",
            "Walk hands back toward your feet and stand tall."
        ),
        animationType = DemoAnimationType.SHOULDER_TAP,
        videoSearchQuery = "inchworm walkout exercise proper form"
    )

    private val reverseLunges = Exercise(
        id = "reverse_lunges",
        name = "Alternating Reverse Lunges",
        targetMuscles = "Glutes · Hamstrings · Balance",
        durationSeconds = 50,
        restAfterSeconds = 20,
        caloriesEstimate = 28,
        repsHint = "8 reps / leg",
        coachingCue = "Step back lightly and keep your front knee tracking over your toes.",
        formSteps = listOf(
            "Stand tall with core braced and hands at chest.",
            "Step one foot back, lowering rear knee close to the mat.",
            "Drive through your front heel to stand and switch legs."
        ),
        animationType = DemoAnimationType.LUNGE,
        videoSearchQuery = "reverse lunge proper form home workout"
    )

    private val cossackLunge = Exercise(
        id = "cossack_lunge",
        name = "Side / Cossack Lunges",
        targetMuscles = "Inner Thighs · Hips · Mobility",
        durationSeconds = 45,
        restAfterSeconds = 20,
        caloriesEstimate = 25,
        repsHint = "6 reps / side",
        coachingCue = "Sit hips back over the bent heel while keeping the opposite leg straight and grounded.",
        formSteps = listOf(
            "Stand in a wide stance with chest lifted.",
            "Shift weight to one side, bending that knee deeply.",
            "Push through the heel back to center and switch sides."
        ),
        animationType = DemoAnimationType.LUNGE,
        videoSearchQuery = "cossack squat lunge proper form tutorial"
    )

    private val mountainClimbers = Exercise(
        id = "mountain_climbers",
        name = "Mountain Climbers",
        targetMuscles = "Core · Cardio · Shoulders",
        durationSeconds = 35,
        restAfterSeconds = 25,
        caloriesEstimate = 27,
        repsHint = "Brisk rhythm",
        coachingCue = "Keep your hips level and drive knees straight toward your chest.",
        formSteps = listOf(
            "Start in a strong high plank with shoulders over wrists.",
            "Pull one knee quickly toward your chest.",
            "Alternate legs swiftly while keeping core locked."
        ),
        animationType = DemoAnimationType.MOUNTAIN_CLIMBER,
        videoSearchQuery = "mountain climbers proper form demonstration"
    )

    private val highKnees = Exercise(
        id = "high_knees",
        name = "High Knees Sprint",
        targetMuscles = "Cardio · Hip Flexors",
        durationSeconds = 35,
        restAfterSeconds = 20,
        caloriesEstimate = 28,
        repsHint = "Quick cadence",
        coachingCue = "Pump your arms briskly and lift knees up toward hip height.",
        formSteps = listOf(
            "Stand tall with elbows bent at 90 degrees.",
            "Drive right knee up sharply while swinging left arm forward.",
            "Land lightly and switch rapidly on the balls of your feet."
        ),
        animationType = DemoAnimationType.HIGH_KNEE,
        videoSearchQuery = "high knees exercise form tutorial"
    )

    private val gluteBridge = Exercise(
        id = "glute_bridge",
        name = "Glute Bridge Hold & Pulse",
        targetMuscles = "Glutes · Lower Back",
        durationSeconds = 45,
        restAfterSeconds = 15,
        caloriesEstimate = 18,
        repsHint = "12–15 reps",
        coachingCue = "Press through your heels and pause at the top for a strong glute squeeze.",
        formSteps = listOf(
            "Lie on your back with knees bent and feet hip-width apart.",
            "Lift hips until shoulders, hips, and knees align.",
            "Lower halfway down with control before pressing up again."
        ),
        animationType = DemoAnimationType.GLUTE_BRIDGE,
        videoSearchQuery = "glute bridge proper form tutorial"
    )

    private val singleLegGluteBridge = Exercise(
        id = "single_leg_glute_bridge",
        name = "Single-Leg Glute Bridge",
        targetMuscles = "Glutes · Hamstrings · Stability",
        durationSeconds = 50,
        restAfterSeconds = 20,
        caloriesEstimate = 22,
        repsHint = "25s / leg",
        coachingCue = "Keep your pelvis completely level as you drive through one grounded heel.",
        formSteps = listOf(
            "Lie on your back with one foot planted and the other leg extended straight.",
            "Squeeze your glute to raise hips cleanly into a straight line.",
            "Switch legs cleanly halfway through without letting hips drop."
        ),
        animationType = DemoAnimationType.GLUTE_BRIDGE,
        videoSearchQuery = "single leg glute bridge proper form"
    )

    private val controlledCrunch = Exercise(
        id = "controlled_crunch",
        name = "Controlled Core Crunches",
        targetMuscles = "Upper Abs",
        durationSeconds = 40,
        restAfterSeconds = 15,
        caloriesEstimate = 16,
        repsHint = "14–16 reps",
        coachingCue = "Exhale as you curl shoulders up and keep your chin relaxed off your chest.",
        formSteps = listOf(
            "Lie flat with knees bent and fingertips lightly behind ears.",
            "Lift shoulder blades off the mat using your abs, not your neck.",
            "Lower slowly until mid-back taps down."
        ),
        animationType = DemoAnimationType.CRUNCH,
        videoSearchQuery = "ab crunches proper form tutorial"
    )

    private val bicycleCrunches = Exercise(
        id = "bicycle_crunches",
        name = "Bicycle Crunches",
        targetMuscles = "Obliques · Core",
        durationSeconds = 45,
        restAfterSeconds = 20,
        caloriesEstimate = 22,
        repsHint = "Slow twist",
        coachingCue = "Rotate your ribcage toward the opposite knee with smooth control.",
        formSteps = listOf(
            "Lift legs to tabletop position and hands gently behind head.",
            "Extend one leg out while bringing opposite shoulder to knee.",
            "Switch sides without pulling on your neck."
        ),
        animationType = DemoAnimationType.BICYCLE_CRUNCH,
        videoSearchQuery = "bicycle crunch proper form demonstration"
    )

    private val deadBug = Exercise(
        id = "dead_bug",
        name = "Dead Bug Core Lock",
        targetMuscles = "Deep Core · Lower Back Shield",
        durationSeconds = 45,
        restAfterSeconds = 15,
        caloriesEstimate = 16,
        repsHint = "10 slow alternations",
        coachingCue = "Press your lower back gently into the floor as opposite arm and leg reach long.",
        formSteps = listOf(
            "Lie on your back with arms reaching up and knees stacked over hips.",
            "Exhale as you slowly lower opposite arm and heel near the mat.",
            "Stop if your lower back arches, then pull back to center."
        ),
        animationType = DemoAnimationType.DEAD_BUG,
        videoSearchQuery = "dead bug exercise proper form deep core"
    )

    private val controlledLegRaises = Exercise(
        id = "controlled_leg_raises",
        name = "Controlled Leg Raises",
        targetMuscles = "Lower Abs · Hip Control",
        durationSeconds = 40,
        restAfterSeconds = 20,
        caloriesEstimate = 21,
        repsHint = "10–12 slow reps",
        coachingCue = "Lower legs only as far as your lower back stays flat against the floor.",
        formSteps = listOf(
            "Lie flat with hands tucked gently beside hips for support.",
            "Raise straight legs up toward 90 degrees smoothly.",
            "Lower slowly with steady tension until heels hover."
        ),
        animationType = DemoAnimationType.HOLLOW_HOLD,
        videoSearchQuery = "lying leg raises proper form lower abs"
    )

    private val supermanHold = Exercise(
        id = "superman_hold",
        name = "Superman Back Extensions",
        targetMuscles = "Lower Back · Posture · Glutes",
        durationSeconds = 40,
        restAfterSeconds = 15,
        caloriesEstimate = 16,
        repsHint = "8 slow holds",
        coachingCue = "Lift chest and thighs smoothly while keeping your gaze down at the mat.",
        formSteps = listOf(
            "Lie face down with arms extended forward and legs straight.",
            "Exhale and gently lift arms, chest, and legs off the floor.",
            "Pause 2 seconds at the top, then lower softly."
        ),
        animationType = DemoAnimationType.SUPERMAN,
        videoSearchQuery = "superman exercise proper form lower back"
    )

    private val burpees = Exercise(
        id = "burpees",
        name = "Power Burpees",
        targetMuscles = "Full Body · Explosive Cardio",
        durationSeconds = 35,
        restAfterSeconds = 30,
        caloriesEstimate = 34,
        repsHint = "8–12 reps",
        coachingCue = "Stay steady, kick feet smoothly into plank, and explode lightly upward.",
        formSteps = listOf(
            "Squat down and place hands firmly on the floor.",
            "Hop feet back to a solid plank position.",
            "Jump feet back to hands and spring up reaching overhead."
        ),
        animationType = DemoAnimationType.BURPEE,
        videoSearchQuery = "burpee proper form beginner and advanced"
    )

    private val shoulderTaps = Exercise(
        id = "shoulder_taps",
        name = "Plank Shoulder Taps",
        targetMuscles = "Core · Stability · Shoulders",
        durationSeconds = 40,
        restAfterSeconds = 20,
        caloriesEstimate = 19,
        repsHint = "16 taps total",
        coachingCue = "Widen your feet slightly and resist swaying your hips side to side.",
        formSteps = listOf(
            "Set up in high plank with glutes and abs engaged.",
            "Lift right hand to tap left shoulder steadily.",
            "Return and alternate with minimal hip rotation."
        ),
        animationType = DemoAnimationType.SHOULDER_TAP,
        videoSearchQuery = "plank shoulder taps proper form"
    )

    private val russianTwists = Exercise(
        id = "russian_twists",
        name = "Seated Russian Twists",
        targetMuscles = "Obliques · Lower Core",
        durationSeconds = 40,
        restAfterSeconds = 20,
        caloriesEstimate = 20,
        repsHint = "20 twists",
        coachingCue = "Keep your spine long and rotate smoothly from your torso.",
        formSteps = listOf(
            "Sit tall, lean back slightly, heels grounded or hovering.",
            "Clasp hands in front of your chest.",
            "Twist gently to each side tracking hands with your eyes."
        ),
        animationType = DemoAnimationType.RUSSIAN_TWIST,
        videoSearchQuery = "russian twist proper form demonstration"
    )

    private val wallSit = Exercise(
        id = "wall_sit",
        name = "Isometric Wall Sit",
        targetMuscles = "Quads · Endurance",
        durationSeconds = 45,
        restAfterSeconds = 20,
        caloriesEstimate = 20,
        repsHint = "Hold at 90°",
        coachingCue = "Press your lower back gently into the wall and breathe calmly.",
        formSteps = listOf(
            "Slide back down a wall until thighs are parallel to floor.",
            "Keep knees aligned directly above your ankles.",
            "Relax shoulders and keep steady nasal breathing."
        ),
        animationType = DemoAnimationType.WALL_SIT,
        videoSearchQuery = "wall sit proper form workout"
    )

    private val calfRaises = Exercise(
        id = "calf_raises",
        name = "Tempo Calf Raises",
        targetMuscles = "Calves · Ankles",
        durationSeconds = 40,
        restAfterSeconds = 15,
        caloriesEstimate = 15,
        repsHint = "16–20 reps",
        coachingCue = "Pause for one full beat at the very top of each lift.",
        formSteps = listOf(
            "Stand tall with feet hip-width apart.",
            "Rise straight up onto the balls of both feet.",
            "Pause briefly, then lower heels slowly with control."
        ),
        animationType = DemoAnimationType.CALF_RAISE,
        videoSearchQuery = "standing calf raises proper form"
    )

    private val overheadStretch = Exercise(
        id = "overhead_stretch",
        name = "Overhead Reach & Open",
        targetMuscles = "Shoulders · Spine · Breathing",
        durationSeconds = 45,
        restAfterSeconds = 15,
        caloriesEstimate = 10,
        repsHint = "Deep breaths",
        coachingCue = "Inhale tall through your nose and exhale slowly as shoulders soften.",
        formSteps = listOf(
            "Stand grounded with feet hip-width apart.",
            "Sweep arms overhead and gently lengthen your spine.",
            "Tilt softly side to side while breathing steadily."
        ),
        animationType = DemoAnimationType.STRETCH,
        videoSearchQuery = "overhead side stretch mobility routine"
    )

    private val neckShoulderRelease = Exercise(
        id = "neck_shoulder_release",
        name = "Neck & Upper Trap Release",
        targetMuscles = "Posture · Neck · Shoulders",
        durationSeconds = 45,
        restAfterSeconds = 10,
        caloriesEstimate = 6,
        repsHint = "Slow gentle rolls",
        coachingCue = "Drop shoulders away from your ears and ease through gentle half-circles.",
        formSteps = listOf(
            "Sit or stand tall with jaw unclenched and spine long.",
            "Draw slow shoulder rolls backward to open the chest.",
            "Tilt head gently left and right, exhaling tension away."
        ),
        animationType = DemoAnimationType.ARM_CIRCLES,
        videoSearchQuery = "neck and shoulder mobility release routine"
    )

    private val pikePushUps = Exercise(
        id = "pike_push_ups",
        name = "Pike Push-Ups",
        targetMuscles = "Shoulders · Triceps · Upper Chest",
        durationSeconds = 40,
        restAfterSeconds = 25,
        caloriesEstimate = 24,
        repsHint = "8–12 reps",
        coachingCue = "Keep hips high in an inverted V and lower your crown slightly ahead of your hands.",
        formSteps = listOf(
            "Start in a downward-dog inverted V with hands shoulder-width apart.",
            "Bend elbows diagonally back, guiding head smoothly toward the floor.",
            "Press firmly through palms to lock arms overhead."
        ),
        animationType = DemoAnimationType.PIKE_PUSH_UP,
        videoSearchQuery = "pike push up proper form calisthenics tutorial"
    )

    private val declinePikeHold = Exercise(
        id = "decline_pike_hold",
        name = "Handstand Prep Pike Hold",
        targetMuscles = "Shoulders · Wrists · Balance",
        durationSeconds = 35,
        restAfterSeconds = 25,
        caloriesEstimate = 20,
        repsHint = "Active shoulder push",
        coachingCue = "Push the floor strongly away through your palms and stack hips over shoulders.",
        formSteps = listOf(
            "Set a tight inverted V with arms locked and fingers gripping the mat.",
            "Shift weight slightly forward over your fingertips.",
            "Breathe calmly while maintaining strong shoulder elevation."
        ),
        animationType = DemoAnimationType.PIKE_PUSH_UP,
        videoSearchQuery = "pike hold handstand progression calisthenics"
    )

    private val diamondPushUps = Exercise(
        id = "diamond_push_ups",
        name = "Diamond Push-Ups",
        targetMuscles = "Triceps · Inner Chest · Core",
        durationSeconds = 40,
        restAfterSeconds = 25,
        caloriesEstimate = 25,
        repsHint = "8–12 reps",
        coachingCue = "Keep elbows tucked close to your ribs and body rigid from head to heels.",
        formSteps = listOf(
            "Place thumbs and index fingers together beneath your chest.",
            "Brace your core and lower your sternum toward your hands.",
            "Drive up steadily without letting hips sag."
        ),
        animationType = DemoAnimationType.PUSH_UP,
        videoSearchQuery = "diamond push up proper form calisthenics"
    )

    private val hollowBodyHold = Exercise(
        id = "hollow_body_hold",
        name = "Hollow Body Hold",
        targetMuscles = "Deep Core · Calisthenics Tension",
        durationSeconds = 35,
        restAfterSeconds = 20,
        caloriesEstimate = 19,
        repsHint = "Full-body tension",
        coachingCue = "Glue your lower back firmly into the mat and point toes straight out.",
        formSteps = listOf(
            "Lie on your back and press your lumbar spine flat to the floor.",
            "Lift shoulders, arms, and straight legs a few inches off the ground.",
            "Hold crisp full-body tension while breathing steadily."
        ),
        animationType = DemoAnimationType.HOLLOW_HOLD,
        videoSearchQuery = "hollow body hold proper form calisthenics"
    )

    // --- Stomach Vacuum & Deep TVA Exercises ---
    private val standingStomachVacuum = Exercise(
        id = "standing_stomach_vacuum",
        name = "Standing Stomach Vacuum",
        targetMuscles = "Transverse Abs (TVA) · Waist Control",
        durationSeconds = 45,
        restAfterSeconds = 20,
        caloriesEstimate = 9,
        repsHint = "3 × 10s draw-in",
        coachingCue = "Exhale all air slowly, draw your navel softly up and under your ribs, and hold calmly.",
        formSteps = listOf(
            "Stand tall with hands lightly on thighs or hips, chest relaxed.",
            "Inhale through your nose, then exhale completely through your mouth.",
            "Pull your belly inward and upward toward your spine; hold 8–12 seconds, then relax and repeat."
        ),
        animationType = DemoAnimationType.STOMACH_VACUUM,
        videoSearchQuery = "standing stomach vacuum exercise proper technique tva"
    )

    private val supineVacuumHold = Exercise(
        id = "supine_vacuum_hold",
        name = "Lying Stomach Vacuum",
        targetMuscles = "Deep Core · TVA Activation",
        durationSeconds = 50,
        restAfterSeconds = 15,
        caloriesEstimate = 8,
        repsHint = "3–4 gentle holds",
        coachingCue = "Easiest place to master vacuum form: fully empty your lungs before gently hollowing your waist.",
        formSteps = listOf(
            "Lie on your back with knees bent and feet flat on the floor.",
            "Take a slow breath in, then exhale every drop of air out.",
            "Draw your belly button inward toward your lower back without straining your neck."
        ),
        animationType = DemoAnimationType.STOMACH_VACUUM,
        videoSearchQuery = "lying supine stomach vacuum beginner tutorial"
    )

    private val quadrupedStomachVacuum = Exercise(
        id = "quadruped_stomach_vacuum",
        name = "All-Fours Stomach Vacuum",
        targetMuscles = "TVA · Waist Tightening · Posture",
        durationSeconds = 50,
        restAfterSeconds = 20,
        caloriesEstimate = 10,
        repsHint = "3 × 12s holds",
        coachingCue = "Use gravity for extra resistance—exhale fully and lift your belly up toward your spine.",
        formSteps = listOf(
            "Start on hands and knees with wrists under shoulders and spine neutral.",
            "Exhale completely while relaxing your stomach downward first.",
            "Smoothly pull your navel straight up toward your spine and hold steady."
        ),
        animationType = DemoAnimationType.STOMACH_VACUUM,
        videoSearchQuery = "quadruped all fours stomach vacuum exercise form"
    )

    private val kneelingVacuumPulse = Exercise(
        id = "kneeling_vacuum_pulse",
        name = "Kneeling Vacuum Pulses",
        targetMuscles = "TVA Endurance · Deep Ab Control",
        durationSeconds = 45,
        restAfterSeconds = 20,
        caloriesEstimate = 11,
        repsHint = "Hold + 8 pulses",
        coachingCue = "After your full exhale and draw-in, perform small rhythmic abdominal tucks without gasping.",
        formSteps = listOf(
            "Kneel tall with hands resting calmly on your thighs.",
            "Exhale all air and draw your waist deeply inward.",
            "Pulse your navel slightly deeper inward and back softly, then inhale to reset."
        ),
        animationType = DemoAnimationType.STOMACH_VACUUM,
        videoSearchQuery = "kneeling stomach vacuum pulses nauli tutorial"
    )

    private val pelvicTiltControl = Exercise(
        id = "pelvic_tilt_control",
        name = "Deep Core Pelvic Tilts",
        targetMuscles = "Lower Abs · TVA · Lumbar Control",
        durationSeconds = 45,
        restAfterSeconds = 15,
        caloriesEstimate = 12,
        repsHint = "12 slow tilts",
        coachingCue = "Gently flatten the curve of your lower back on every exhale while hugging your ribs down.",
        formSteps = listOf(
            "Lie face up with knees bent and feet flat.",
            "Exhale slowly and tilt your pelvis to press lower back softly into the mat.",
            "Hold 2 seconds, inhale to neutral, and repeat smoothly."
        ),
        animationType = DemoAnimationType.GLUTE_BRIDGE,
        videoSearchQuery = "posterior pelvic tilt exercise deep core"
    )

    // --- Mental Focus & Breathwork Exercises ---
    private val boxBreathingFocus = Exercise(
        id = "box_breathing_focus",
        name = "Box Breathing (4-4-4-4)",
        targetMuscles = "Mental Focus · Calm Nervous System",
        durationSeconds = 60,
        restAfterSeconds = 10,
        caloriesEstimate = 5,
        repsHint = "4s in · hold · out · hold",
        coachingCue = "Inhale 4 seconds, hold 4, exhale 4, hold empty 4. Keep shoulders soft and attention sharp.",
        formSteps = listOf(
            "Sit tall with spine upright, jaw relaxed, and hands on knees.",
            "Inhale quietly through your nose for 4 full counts.",
            "Hold 4 counts, exhale smoothly 4 counts, pause empty 4 counts."
        ),
        animationType = DemoAnimationType.BREATH_FOCUS,
        videoSearchQuery = "box breathing 4 4 4 4 focus technique"
    )

    private val singlePointFocus = Exercise(
        id = "single_point_focus",
        name = "Single-Point Gaze & Breath",
        targetMuscles = "Attention · Clarity · Posture",
        durationSeconds = 60,
        restAfterSeconds = 10,
        caloriesEstimate = 5,
        repsHint = "Soft steady gaze",
        coachingCue = "Rest your eyes on one still point ahead. Whenever thoughts drift, return calmly to your exhale.",
        formSteps = listOf(
            "Choose a calm spot at eye level about 2 meters ahead.",
            "Keep your posture tall and breathe slowly through your nose.",
            "Count each exhale from 1 to 10, restarting gently if distracted."
        ),
        animationType = DemoAnimationType.BREATH_FOCUS,
        videoSearchQuery = "single point focus breathing exercise concentration"
    )

    private val diaphragmaticReset = Exercise(
        id = "diaphragmatic_reset",
        name = "Belly Breath Reset",
        targetMuscles = "Diaphragm · Recovery · Focus",
        durationSeconds = 50,
        restAfterSeconds = 10,
        caloriesEstimate = 5,
        repsHint = "Long slow exhales",
        coachingCue = "Let your ribs and belly expand 360° on the inhale, then melt down completely on a 6-second exhale.",
        formSteps = listOf(
            "Rest one hand on your chest and one on your lower belly.",
            "Breathe in smoothly so the lower hand rises while shoulders stay quiet.",
            "Exhale longer than you inhale to clear mental clutter."
        ),
        animationType = DemoAnimationType.BREATH_FOCUS,
        videoSearchQuery = "diaphragmatic belly breathing exercise stress relief"
    )

    private val craneBalanceFocus = Exercise(
        id = "crane_balance_focus",
        name = "Crane Stance Balance",
        targetMuscles = "Focus · Ankles · Hip Stability",
        durationSeconds = 45,
        restAfterSeconds = 15,
        caloriesEstimate = 16,
        repsHint = "Switch legs at halfway",
        coachingCue = "Fix your gaze on one still point, raise one knee steadily, and calm your breath.",
        formSteps = listOf(
            "Root one foot flat on the floor with toes spread lightly.",
            "Lift opposite knee to hip height while holding steady martial posture.",
            "Switch legs at halfway without rushing the transition."
        ),
        animationType = DemoAnimationType.MARTIAL_KICK,
        videoSearchQuery = "kung fu crane stance balance tutorial"
    )

    // --- Martial Arts & Calisthenics ---
    private val horseStanceHold = Exercise(
        id = "horse_stance_hold",
        name = "Ma Bu Horse Stance",
        targetMuscles = "Quads · Hips · Rooted Balance",
        durationSeconds = 45,
        restAfterSeconds = 25,
        caloriesEstimate = 24,
        repsHint = "Low rooted hold",
        coachingCue = "Sink low with thighs near parallel, spine upright, and fists chambered at your waist.",
        formSteps = listOf(
            "Step feet wide apart (about 1.5–2 shoulder widths), toes pointing forward.",
            "Sink hips straight down, keeping knees pressed outward over ankles.",
            "Chamber fists tightly at your ribs, shoulders relaxed, steady breath."
        ),
        animationType = DemoAnimationType.HORSE_STANCE,
        videoSearchQuery = "kung fu ma bu horse stance tutorial proper form"
    )

    private val bowStancePalmStrike = Exercise(
        id = "bow_stance_palm",
        name = "Gong Bu Palm Strikes",
        targetMuscles = "Legs · Core · Shoulders · Power",
        durationSeconds = 45,
        restAfterSeconds = 20,
        caloriesEstimate = 26,
        repsHint = "12 alternating strikes",
        coachingCue = "Drive power from your back heel through your hip twist into an extending palm.",
        formSteps = listOf(
            "Drop into a long bow stance with front knee bent and back leg straight.",
            "Rotate hips crisply forward as you extend the opposite open palm.",
            "Chamber the opposite fist tightly to your hip and alternate rhythmically."
        ),
        animationType = DemoAnimationType.JAB_CROSS,
        videoSearchQuery = "changquan long fist gong bu bow stance palm strike"
    )

    private val longFistSnapKick = Exercise(
        id = "long_fist_snap_kick",
        name = "Long Fist Snap Kicks",
        targetMuscles = "Hip Flexors · Hamstrings · Balance",
        durationSeconds = 45,
        restAfterSeconds = 20,
        caloriesEstimate = 29,
        repsHint = "10 kicks / leg",
        coachingCue = "Stand tall, snap the leg up cleanly without rounding your back, and land softly.",
        formSteps = listOf(
            "Start balanced with arms extended wide in Changquan guard.",
            "Drive one straight leg upward swiftly toward your opposite palm.",
            "Control the descent and switch legs with smooth rhythm."
        ),
        animationType = DemoAnimationType.MARTIAL_KICK,
        videoSearchQuery = "changquan straight leg kick zheng ti tui kung fu tutorial"
    )

    private val dragonTwistFlow = Exercise(
        id = "dragon_twist_flow",
        name = "Dragon Core Twists",
        targetMuscles = "Obliques · Rotational Power",
        durationSeconds = 40,
        restAfterSeconds = 20,
        caloriesEstimate = 21,
        repsHint = "16 controlled twists",
        coachingCue = "Root through your sit bones and rotate smoothly from your waist.",
        formSteps = listOf(
            "Sit tall with spine long, heels grounded or hovering.",
            "Sweep both palms smoothly across from hip to hip.",
            "Exhale sharply at each end point to engage obliques."
        ),
        animationType = DemoAnimationType.RUSSIAN_TWIST,
        videoSearchQuery = "martial arts rotational core twist workout"
    )

    private val jabCrossCombo = Exercise(
        id = "jab_cross_combo",
        name = "Shadowboxing Jab-Cross",
        targetMuscles = "Shoulders · Core · Cardio",
        durationSeconds = 45,
        restAfterSeconds = 20,
        caloriesEstimate = 32,
        repsHint = "Brisk combinations",
        coachingCue = "Stay light on your feet, snap punches straight out, and return hands to your guard.",
        formSteps = listOf(
            "Set a balanced athletic stance with chin tucked and fists near cheekbones.",
            "Snap lead jab, rotate back hip into a sharp cross punch.",
            "Reset guard instantly and keep light footwork rhythm."
        ),
        animationType = DemoAnimationType.JAB_CROSS,
        videoSearchQuery = "shadowboxing jab cross beginner cardio workout"
    )

    private val slowHorseBreath = Exercise(
        id = "slow_horse_breath",
        name = "Tai Chi Stance Breathing",
        targetMuscles = "Hips · Posture · Calm Focus",
        durationSeconds = 50,
        restAfterSeconds = 15,
        caloriesEstimate = 14,
        repsHint = "Slow deep breaths",
        coachingCue = "Inhale slowly as arms float upward; exhale deeply while sinking softly into the stance.",
        formSteps = listOf(
            "Stand wide with knees slightly soft and spine vertically aligned.",
            "Raise palms smoothly on a 4-second nasal inhale.",
            "Press palms gently downward on a slow 4-second exhale."
        ),
        animationType = DemoAnimationType.HORSE_STANCE,
        videoSearchQuery = "tai chi horse stance breathing flow beginner"
    )

    // --- Tendinous Muscles & Joint Resilience Exercises ---

    private val isometricCalfHold = Exercise(
        id = "isometric_calf_hold",
        name = "Isometric Calf Tendon Hold",
        targetMuscles = "Achilles Tendon · Soleus · Ankles",
        durationSeconds = 45,
        restAfterSeconds = 20,
        caloriesEstimate = 16,
        repsHint = "Steady top hold",
        coachingCue = "Rise smoothly onto the balls of your feet and hold calmly at peak tension without bouncing.",
        formSteps = listOf(
            "Stand tall near a wall for light balance, feet hip-width apart.",
            "Lift both heels high over 2 seconds keeping weight across the big toe.",
            "Hold completely still at the top for steady Achilles tendon loading."
        ),
        animationType = DemoAnimationType.CALF_RAISE,
        videoSearchQuery = "isometric calf raise hold achilles tendon rehab"
    )

    private val slowEccentricCalfDrop = Exercise(
        id = "slow_eccentric_calf_drop",
        name = "Slow Eccentric Calf Lowering",
        targetMuscles = "Achilles Tendon · Calves · Feet",
        durationSeconds = 45,
        restAfterSeconds = 20,
        caloriesEstimate = 18,
        repsHint = "4s lower per rep",
        coachingCue = "Lift up with both feet, then lower slowly for a full 4 seconds to remodel tendon strength.",
        formSteps = listOf(
            "Press up strongly onto the balls of both feet.",
            "Shift weight smoothly to one foot or stay balanced with soft knees.",
            "Take 4 controlled seconds to lower your heels back down."
        ),
        animationType = DemoAnimationType.CALF_RAISE,
        videoSearchQuery = "slow eccentric calf lowering achilles tendon strengthening"
    )

    private val spanishSquatIsoHold = Exercise(
        id = "spanish_squat_iso_hold",
        name = "Patellar Isometric Squat Hold",
        targetMuscles = "Patellar Tendon · Quads · Knees",
        durationSeconds = 45,
        restAfterSeconds = 25,
        caloriesEstimate = 21,
        repsHint = "45s static hold",
        coachingCue = "Keep shins vertical against the wall and breathe deeply as your patellar tendons build stiffness.",
        formSteps = listOf(
            "Press your upper back firmly into a wall with feet slightly forward.",
            "Slide down to a pain-free 60–90° knee bend with knees tracking over toes.",
            "Hold rock-steady for the full interval while breathing slowly through your nose."
        ),
        animationType = DemoAnimationType.WALL_SIT,
        videoSearchQuery = "isometric wall sit patellar tendon loading protocol"
    )

    private val singleLegWallSitIso = Exercise(
        id = "single_leg_wall_sit_iso",
        name = "Single-Leg Tendon Wall Sit",
        targetMuscles = "Patellar & Quad Tendon · Knees",
        durationSeconds = 40,
        restAfterSeconds = 25,
        caloriesEstimate = 23,
        repsHint = "20s / leg",
        coachingCue = "Keep hips level and knee stacked over your mid-foot as you switch halfway through.",
        formSteps = listOf(
            "Set into a solid wall sit slightly higher than parallel.",
            "Extend or gently lift one heel off the floor to load the working knee tendon.",
            "Hold steadily for 20 seconds, then swap smoothly to the opposite leg."
        ),
        animationType = DemoAnimationType.WALL_SIT,
        videoSearchQuery = "single leg isometric wall sit knee tendon strength"
    )

    private val hamstringIsoBridge = Exercise(
        id = "hamstring_iso_bridge",
        name = "Isometric Hamstring Bridge",
        targetMuscles = "Hamstring Tendons · Glutes · Posterior Chain",
        durationSeconds = 45,
        restAfterSeconds = 20,
        caloriesEstimate = 18,
        repsHint = "Long-lever hold",
        coachingCue = "Walk heels slightly farther away, dig heels down gently, and hold hips lifted without arching your low back.",
        formSteps = listOf(
            "Lie on your back with knees bent slightly wider than 90 degrees.",
            "Press heels firmly into the floor and lift hips into a clean straight line.",
            "Hold static tension behind your thighs while breathing steadily."
        ),
        animationType = DemoAnimationType.GLUTE_BRIDGE,
        videoSearchQuery = "long lever isometric hamstring bridge tendon exercise"
    )

    private val wristFlexorTendonLoad = Exercise(
        id = "wrist_flexor_tendon_load",
        name = "Wrist & Forearm Tendon Press",
        targetMuscles = "Wrist Flexors · Forearm Tendons",
        durationSeconds = 40,
        restAfterSeconds = 15,
        caloriesEstimate = 12,
        repsHint = "Gentle 60–70% effort",
        coachingCue = "Press palms together at chest height and build smooth isometric tension through wrists and forearms.",
        formSteps = listOf(
            "Stand or sit tall with elbows wide and palms pressed together at chest level.",
            "Drive heels of palms inward gently to wake wrist flexor tendons without pain.",
            "Hold steadily for 10 seconds, relax 3 seconds, and repeat throughout."
        ),
        animationType = DemoAnimationType.TENDON_HOLD,
        videoSearchQuery = "isometric wrist forearm tendon strengthening exercises"
    )

    private val fingerClawGripIso = Exercise(
        id = "finger_claw_grip_iso",
        name = "Iron Finger & Forearm Hold",
        targetMuscles = "Finger Tendons · Grip · Elbows",
        durationSeconds = 40,
        restAfterSeconds = 20,
        caloriesEstimate = 14,
        repsHint = "5s flex / 3s ease",
        coachingCue = "Curl fingers into a strong martial claw, tense from fingertips to elbow tendons, and exhale evenly.",
        formSteps = listOf(
            "Extend arms strongly forward at shoulder height with shoulders packed down.",
            "Spread fingers wide, then curl joints into a firm claw grip with steady tension.",
            "Hold 5 seconds at controlled effort, release softly, and repeat."
        ),
        animationType = DemoAnimationType.TENDON_HOLD,
        videoSearchQuery = "kung fu eagle claw finger tendon grip isometric training"
    )

    private val yiJinJingTendonPull = Exercise(
        id = "yi_jin_jing_tendon_pull",
        name = "Yi Jin Jing Tendon Pull",
        targetMuscles = "Fascia · Spine · Shoulder Tendons",
        durationSeconds = 50,
        restAfterSeconds = 15,
        caloriesEstimate = 13,
        repsHint = "Slow elastic stretch",
        coachingCue = "Lengthen from heels to fingertips like drawing a bowstring; pause calmly at gentle full tension.",
        formSteps = listOf(
            "Stand tall with feet hip-width apart and tailbone slightly tucked.",
            "Reach arms overhead and outward on an inhale, feeling elastic length through ribs and shoulders.",
            "Hold soft steady traction for 4 seconds, then ease down smoothly on your exhale."
        ),
        animationType = DemoAnimationType.STRETCH,
        videoSearchQuery = "yi jin jing tendon changing classic stretching exercises"
    )

    private val rotatorCuffIsoHold = Exercise(
        id = "rotator_cuff_iso_hold",
        name = "Shoulder Tendon Scapular Hold",
        targetMuscles = "Rotator Cuff · Shoulder Tendons · Upper Back",
        durationSeconds = 40,
        restAfterSeconds = 20,
        caloriesEstimate = 16,
        repsHint = "Thumbs-up Y hold",
        coachingCue = "Keep your neck long, squeeze shoulder blades gently down, and hover arms calmly off the mat.",
        formSteps = listOf(
            "Lie face down with forehead resting lightly and arms angled in a Y shape.",
            "Point thumbs toward the ceiling and lift arms a few inches with zero shrugging.",
            "Hold steady isometric tension in your rear shoulders and upper back."
        ),
        animationType = DemoAnimationType.SUPERMAN,
        videoSearchQuery = "prone Y isometric rotator cuff shoulder tendon exercise"
    )

    private val elbowTricepIsoHold = Exercise(
        id = "elbow_tricep_iso_hold",
        name = "Elbow & Tricep Isometric Hold",
        targetMuscles = "Tricep Tendon · Elbows · Shoulders",
        durationSeconds = 40,
        restAfterSeconds = 25,
        caloriesEstimate = 19,
        repsHint = "Half-bend static hold",
        coachingCue = "Lower halfway into a supported dip with elbows tucked back and hold steady joint control.",
        formSteps = listOf(
            "Place hands firmly on a sturdy chair edge or mat behind you with chest proud.",
            "Bend elbows back gently to a pain-free quarter or half depth.",
            "Hold smoothly without sinking into your shoulders, breathing evenly."
        ),
        animationType = DemoAnimationType.TRICEP_DIP,
        videoSearchQuery = "tricep tendon isometric dip hold elbow strengthening"
    )

    // --- Active Recovery, Cool-Down & Restoration Exercises ---

    private val childPoseSpineReset = Exercise(
        id = "child_pose_spine_reset",
        name = "Child's Pose Spine Reset",
        targetMuscles = "Lower Back · Hips · Shoulders",
        durationSeconds = 50,
        restAfterSeconds = 10,
        caloriesEstimate = 6,
        repsHint = "Deep back breaths",
        coachingCue = "Sink hips softly toward your heels, reach arms long, and expand your lower ribs on every inhale.",
        formSteps = listOf(
            "Kneel comfortably with big toes touching and knees slightly wide.",
            "Walk hands forward until your forehead rests lightly on the mat.",
            "Take slow nasal breaths, relaxing your jaw, neck, and lower back."
        ),
        animationType = DemoAnimationType.STRETCH,
        videoSearchQuery = "childs pose lower back recovery stretch tutorial"
    )

    private val legsUpWallFlush = Exercise(
        id = "legs_up_wall_flush",
        name = "Legs-Up-the-Wall Reset",
        targetMuscles = "Circulation · Legs · Nervous System",
        durationSeconds = 60,
        restAfterSeconds = 10,
        caloriesEstimate = 5,
        repsHint = "Slow 4-6 breathing",
        coachingCue = "Rest both legs gently upward against a wall so fluid drains and your heart rate settles calmly.",
        formSteps = listOf(
            "Sit sideways near a wall and swing both legs smoothly upward as you lie back.",
            "Keep knees soft and arms relaxed out to your sides, palms up.",
            "Breathe in for 4 seconds and exhale slowly for 6 seconds throughout."
        ),
        animationType = DemoAnimationType.BREATH_FOCUS,
        videoSearchQuery = "legs up the wall viparita karani recovery stretch"
    )

    private val figureFourHipRelease = Exercise(
        id = "figure_four_hip_release",
        name = "Figure-4 Hip & Glute Release",
        targetMuscles = "Glutes · Hips · Outer Thighs",
        durationSeconds = 50,
        restAfterSeconds = 10,
        caloriesEstimate = 8,
        repsHint = "25s / side",
        coachingCue = "Cross one ankle above the opposite knee and ease your thigh gently closer while keeping tailbone heavy.",
        formSteps = listOf(
            "Lie on your back with knees bent and feet flat on the floor.",
            "Rest right ankle across left knee and soften the hip outward.",
            "Hold calmly for 25 seconds with relaxed shoulders, then switch sides."
        ),
        animationType = DemoAnimationType.GLUTE_BRIDGE,
        videoSearchQuery = "supine figure 4 stretch glutes hips recovery"
    )

    private val catCowSpineFlow = Exercise(
        id = "cat_cow_spine_flow",
        name = "Cat-Cow Spine Decompression",
        targetMuscles = "Spine · Lower Back · Neck",
        durationSeconds = 45,
        restAfterSeconds = 10,
        caloriesEstimate = 9,
        repsHint = "Slow breath waves",
        coachingCue = "Inhale to softly lift chest and tailbone; exhale to round the spine smoothly like an uncoiling wave.",
        formSteps = listOf(
            "Set hands under shoulders and knees under hips on a comfortable surface.",
            "On an inhale, drop belly softly and look slightly forward without pinching your neck.",
            "On a long exhale, press hands gently down and arch spine toward the ceiling."
        ),
        animationType = DemoAnimationType.STRETCH,
        videoSearchQuery = "cat cow stretch spine mobility active recovery"
    )

    private val gentleKneeRockerFlush = Exercise(
        id = "gentle_knee_rocker_flush",
        name = "Supine Knee-Sway Flush",
        targetMuscles = "Lower Back · Pelvis · Obliques",
        durationSeconds = 45,
        restAfterSeconds = 10,
        caloriesEstimate = 7,
        repsHint = "Easy side-to-side",
        coachingCue = "Let both bent knees drift softly left and right while keeping shoulder blades resting lightly down.",
        formSteps = listOf(
            "Lie flat on your back with knees bent and feet slightly wider than hips.",
            "Spread arms out wide to anchor your upper body comfortably.",
            "Windshield-wiper both knees slowly side to side with zero forcing."
        ),
        animationType = DemoAnimationType.TORSO_TWIST,
        videoSearchQuery = "windshield wiper supine knee sway lower back recovery"
    )

    private val ankleCalfDecompression = Exercise(
        id = "ankle_calf_decompression",
        name = "Ankle Pumps & Calf Flush",
        targetMuscles = "Calves · Achilles · Circulation",
        durationSeconds = 40,
        restAfterSeconds = 10,
        caloriesEstimate = 8,
        repsHint = "Smooth rhythmic pumps",
        coachingCue = "Point and gently pull toes back in a relaxed rhythm to flush tired calves and loosen tight ankles.",
        formSteps = listOf(
            "Sit comfortably or stand holding light support with knees relaxed.",
            "Slowly rise onto balls of feet and lower heels gently down without straining.",
            "Roll each ankle lightly halfway through to boost blood flow."
        ),
        animationType = DemoAnimationType.CALF_RAISE,
        videoSearchQuery = "ankle pumps calf flush active recovery exercise"
    )

    private val physiologicalSighRecovery = Exercise(
        id = "physiological_sigh_recovery",
        name = "Double-Inhale Sigh Recovery",
        targetMuscles = "Nervous System · Stress Relief · Lungs",
        durationSeconds = 50,
        restAfterSeconds = 10,
        caloriesEstimate = 5,
        repsHint = "2 nasal inhales + long sigh",
        coachingCue = "Take one full nasal inhale, add a short top-off sip of air, then release a long slow mouth exhale.",
        formSteps = listOf(
            "Sit tall or lie back with shoulders dropped and hands resting loosely.",
            "Inhale through your nose to 80%, then take a quick second inhale to top up.",
            "Exhale slowly and completely through relaxed lips for 6–8 seconds."
        ),
        animationType = DemoAnimationType.BREATH_FOCUS,
        videoSearchQuery = "physiological sigh breathing technique recovery calm"
    )

    private val shoulderChestOpener = Exercise(
        id = "shoulder_chest_opener",
        name = "Chest & Thoracic Opener",
        targetMuscles = "Chest · Shoulders · Upper Back",
        durationSeconds = 45,
        restAfterSeconds = 10,
        caloriesEstimate = 8,
        repsHint = "Wide slow arcs",
        coachingCue = "Sweep arms wide in slow open circles to unwind hunched posture and restore easy breathing space.",
        formSteps = listOf(
            "Stand or sit upright with knees soft and chin level.",
            "Trace slow, wide backward circles letting your chest open gently.",
            "Exhale whenever arms sweep down and soften tension across your collarbones."
        ),
        animationType = DemoAnimationType.ARM_CIRCLES,
        videoSearchQuery = "chest thoracic opener shoulder recovery stretch"
    )

    /**
     * Master searchable list of all unique exercises used by both catalog routines and the AI Workout Builder.
     */
    val allExercises: List<Exercise> by lazy {
        listOf(
            // Tendon & Joints
            wristFlexorTendonLoad,
            fingerClawGripIso,
            isometricCalfHold,
            slowEccentricCalfDrop,
            spanishSquatIsoHold,
            singleLegWallSitIso,
            hamstringIsoBridge,
            yiJinJingTendonPull,
            rotatorCuffIsoHold,
            elbowTricepIsoHold,
            // Vacuum Belly & Breath/Focus
            standingStomachVacuum,
            supineVacuumHold,
            quadrupedStomachVacuum,
            kneelingVacuumPulse,
            pelvicTiltControl,
            boxBreathingFocus,
            singlePointFocus,
            diaphragmaticReset,
            craneBalanceFocus,
            // Strength, Core & Posture
            bodyweightSquats,
            wideSumoSquat,
            explosiveJumpSquats,
            reverseLunges,
            cossackLunge,
            gluteBridge,
            singleLegGluteBridge,
            wallSit,
            calfRaises,
            beginnerWallPushUps,
            inclineOrStandardPushUps,
            diamondPushUps,
            archerPushUps,
            pikePushUps,
            declinePikeHold,
            tricepFloorDips,
            inchwormWalkout,
            shoulderTaps,
            forearmPlank,
            sidePlankHold,
            hollowBodyHold,
            controlledCrunch,
            bicycleCrunches,
            deadBug,
            controlledLegRaises,
            russianTwists,
            supermanHold,
            overheadStretch,
            neckShoulderRelease,
            // Calisthenics, Kung Fu & Cardio
            horseStanceHold,
            bowStancePalmStrike,
            longFistSnapKick,
            dragonTwistFlow,
            jabCrossCombo,
            slowHorseBreath,
            jumpingJacks,
            mountainClimbers,
            highKnees,
            burpees,
            // Recovery & Cool-Down
            childPoseSpineReset,
            legsUpWallFlush,
            figureFourHipRelease,
            catCowSpineFlow,
            gentleKneeRockerFlush,
            ankleCalfDecompression,
            physiologicalSighRecovery,
            shoulderChestOpener
        )
    }

    val routines: List<WorkoutRoutine> = listOf(
        WorkoutRoutine(
            id = "post_workout_cooldown",
            title = "Post-Workout Cool-Down",
            subtitle = "Lower heart rate, release tight hips and shoulders, and speed up recovery after training.",
            category = "Recovery",
            difficulty = "Beginner",
            equipment = "Mat Optional",
            imageRes = R.drawable.img_card_mobility,
            accentTag = "Cool-Down",
            exercises = listOf(
                physiologicalSighRecovery,
                shoulderChestOpener,
                figureFourHipRelease,
                childPoseSpineReset,
                ankleCalfDecompression
            )
        ),
        WorkoutRoutine(
            id = "active_recovery_flush",
            title = "Active Recovery Flush",
            subtitle = "Gentle circulation, spine decompression, and lower-body relief for rest days.",
            category = "Recovery",
            difficulty = "Medium",
            equipment = "Mat Optional",
            imageRes = R.drawable.img_card_mobility,
            accentTag = "Active Rest",
            exercises = listOf(
                catCowSpineFlow,
                gentleKneeRockerFlush,
                figureFourHipRelease,
                overheadStretch,
                ankleCalfDecompression,
                legsUpWallFlush
            )
        ),
        WorkoutRoutine(
            id = "deep_athletic_recovery",
            title = "Deep Full-Body Reset",
            subtitle = "Restorative fascia release, hip decompression, and nervous-system breathwork for athletes.",
            category = "Recovery",
            difficulty = "Advanced",
            equipment = "Mat & Wall",
            imageRes = R.drawable.img_card_mobility,
            accentTag = "Full Reset",
            exercises = listOf(
                yiJinJingTendonPull,
                shoulderChestOpener,
                catCowSpineFlow,
                gentleKneeRockerFlush,
                legsUpWallFlush,
                physiologicalSighRecovery
            )
        ),
        WorkoutRoutine(
            id = "tendon_starter_shield",
            title = "Tendon & Joint Starter",
            subtitle = "Gentle isometric holds to nourish wrist, Achilles, knee, hamstring, and fascia tendons.",
            category = "Tendon & Joints",
            difficulty = "Beginner",
            equipment = "Wall Optional",
            imageRes = R.drawable.img_card_mobility,
            accentTag = "Tendon Care",
            exercises = listOf(
                wristFlexorTendonLoad,
                isometricCalfHold,
                spanishSquatIsoHold,
                hamstringIsoBridge,
                yiJinJingTendonPull
            )
        ),
        WorkoutRoutine(
            id = "tendon_elastic_strength",
            title = "Elastic Tendon Builder",
            subtitle = "Slow eccentrics and sustained isometric loading for durable knees, ankles, elbows, and shoulders.",
            category = "Tendon & Joints",
            difficulty = "Medium",
            equipment = "Wall Optional",
            imageRes = R.drawable.img_card_mobility,
            accentTag = "Isometric",
            exercises = listOf(
                yiJinJingTendonPull,
                slowEccentricCalfDrop,
                spanishSquatIsoHold,
                elbowTricepIsoHold,
                rotatorCuffIsoHold,
                hamstringIsoBridge
            )
        ),
        WorkoutRoutine(
            id = "iron_tendon_yi_jin",
            title = "Iron Tendon (Yi Jin Jing)",
            subtitle = "Traditional tendon-conditioning flow mixing martial grip holds, single-leg isometrics, and elastic pulls.",
            category = "Tendon & Joints",
            difficulty = "Advanced",
            equipment = "Wall Optional",
            imageRes = R.drawable.img_hero_workout,
            accentTag = "Elite Tendon",
            exercises = listOf(
                fingerClawGripIso,
                singleLegWallSitIso,
                slowEccentricCalfDrop,
                elbowTricepIsoHold,
                yiJinJingTendonPull,
                rotatorCuffIsoHold
            )
        ),
        WorkoutRoutine(
            id = "morning_energizer",
            title = "Morning Energizer",
            subtitle = "Wake up joints, raise heart rate, and spark clean daily focus.",
            category = "Full Body",
            difficulty = "Beginner",
            equipment = "No Equipment",
            imageRes = R.drawable.img_hero_workout,
            accentTag = "Daily Pick",
            exercises = listOf(
                overheadStretch,
                jumpingJacks,
                bodyweightSquats,
                beginnerWallPushUps,
                forearmPlank,
                gluteBridge
            )
        ),
        WorkoutRoutine(
            id = "vacuum_belly_beginner",
            title = "Stomach Vacuum Starter",
            subtitle = "Gentle TVA activation and breath control to flatten and tighten your waistline.",
            category = "Vacuum Belly",
            difficulty = "Beginner",
            equipment = "Mat Optional",
            imageRes = R.drawable.img_card_mobility,
            accentTag = "Vacuum",
            exercises = listOf(
                diaphragmaticReset,
                supineVacuumHold,
                pelvicTiltControl,
                standingStomachVacuum,
                deadBug
            )
        ),
        WorkoutRoutine(
            id = "vacuum_belly_sculpt",
            title = "Tight Waist Vacuum Flow",
            subtitle = "Combine lying, standing, and all-fours vacuums for deep core tension.",
            category = "Vacuum Belly",
            difficulty = "Medium",
            equipment = "Mat Optional",
            imageRes = R.drawable.img_card_mobility,
            accentTag = "Deep TVA",
            exercises = listOf(
                standingStomachVacuum,
                quadrupedStomachVacuum,
                kneelingVacuumPulse,
                deadBug,
                forearmPlank,
                diaphragmaticReset
            )
        ),
        WorkoutRoutine(
            id = "vacuum_belly_advanced",
            title = "Iron TVA Vacuum & Core",
            subtitle = "Strict vacuum holds paired with hollow body and anti-extension tension drills.",
            category = "Vacuum Belly",
            difficulty = "Advanced",
            equipment = "Mat Optional",
            imageRes = R.drawable.img_card_burn,
            accentTag = "Elite Core",
            exercises = listOf(
                quadrupedStomachVacuum,
                kneelingVacuumPulse,
                hollowBodyHold,
                sidePlankHold,
                controlledLegRaises,
                standingStomachVacuum
            )
        ),
        WorkoutRoutine(
            id = "deep_focus_reset",
            title = "Deep Focus & Breath Reset",
            subtitle = "Clear mental fog, calm stress, and lock in crisp concentration in minutes.",
            category = "Focus",
            difficulty = "Beginner",
            equipment = "No Equipment",
            imageRes = R.drawable.img_card_mobility,
            accentTag = "Calm Mind",
            exercises = listOf(
                neckShoulderRelease,
                diaphragmaticReset,
                boxBreathingFocus,
                singlePointFocus,
                overheadStretch
            )
        ),
        WorkoutRoutine(
            id = "warrior_mind_focus",
            title = "Calm Mind & Balance Flow",
            subtitle = "Sharpen attention with single-point gaze, box breath, and rooted balance holds.",
            category = "Focus",
            difficulty = "Medium",
            equipment = "No Equipment",
            imageRes = R.drawable.img_card_mobility,
            accentTag = "Focus Flow",
            exercises = listOf(
                boxBreathingFocus,
                craneBalanceFocus,
                slowHorseBreath,
                singlePointFocus,
                cossackLunge,
                diaphragmaticReset
            )
        ),
        WorkoutRoutine(
            id = "full_body_burn",
            title = "Full Body Burn",
            subtitle = "Balanced bodyweight circuit to build strength and torch calories.",
            category = "Full Body",
            difficulty = "Medium",
            equipment = "No Equipment",
            imageRes = R.drawable.img_card_burn,
            accentTag = "High Burn",
            exercises = listOf(
                jumpingJacks,
                bodyweightSquats,
                inclineOrStandardPushUps,
                reverseLunges,
                mountainClimbers,
                shoulderTaps,
                forearmPlank
            )
        ),
        WorkoutRoutine(
            id = "core_sculpt",
            title = "Core Sculpt 10",
            subtitle = "Targeted ab stability, oblique rotation, and deep trunk strength.",
            category = "Core",
            difficulty = "Medium",
            equipment = "Mat Optional",
            imageRes = R.drawable.img_card_mobility,
            accentTag = "Abs & Stability",
            exercises = listOf(
                forearmPlank,
                controlledCrunch,
                bicycleCrunches,
                shoulderTaps,
                russianTwists,
                mountainClimbers
            )
        ),
        WorkoutRoutine(
            id = "core_advanced",
            title = "Shredded Core & Obliques",
            subtitle = "Advanced trunk control mixing hollow holds, side planks, and leg raises.",
            category = "Core",
            difficulty = "Advanced",
            equipment = "Mat Optional",
            imageRes = R.drawable.img_card_burn,
            accentTag = "Hardcore Abs",
            exercises = listOf(
                hollowBodyHold,
                controlledLegRaises,
                sidePlankHold,
                bicycleCrunches,
                dragonTwistFlow,
                mountainClimbers
            )
        ),
        WorkoutRoutine(
            id = "upper_body_starter",
            title = "Chest, Arms & Back Starter",
            subtitle = "Build clean upper-body pushing strength with joint-friendly beginner angles.",
            category = "Upper Body",
            difficulty = "Beginner",
            equipment = "No Equipment",
            imageRes = R.drawable.img_card_burn,
            accentTag = "Upper Focus",
            exercises = listOf(
                neckShoulderRelease,
                beginnerWallPushUps,
                tricepFloorDips,
                supermanHold,
                inchwormWalkout,
                forearmPlank
            )
        ),
        WorkoutRoutine(
            id = "upper_body_focused",
            title = "Arms, Shoulders & Chest",
            subtitle = "Sculpt your entire upper body with focused push, shoulder, and tricep work.",
            category = "Upper Body",
            difficulty = "Medium",
            equipment = "No Equipment",
            imageRes = R.drawable.img_hero_workout,
            accentTag = "Upper Strength",
            exercises = listOf(
                inclineOrStandardPushUps,
                pikePushUps,
                tricepFloorDips,
                diamondPushUps,
                shoulderTaps,
                supermanHold
            )
        ),
        WorkoutRoutine(
            id = "upper_body_elite",
            title = "Elite Upper Body Strength",
            subtitle = "Demanding unilateral pushing, vertical holds, and iron shoulder endurance.",
            category = "Upper Body",
            difficulty = "Advanced",
            equipment = "No Equipment",
            imageRes = R.drawable.img_hero_workout,
            accentTag = "Advanced",
            exercises = listOf(
                archerPushUps,
                declinePikeHold,
                diamondPushUps,
                pikePushUps,
                tricepFloorDips,
                shoulderTaps
            )
        ),
        WorkoutRoutine(
            id = "lower_body_beginner",
            title = "Beginner Legs & Glutes",
            subtitle = "Steady low-impact leg strength, hip support, and ankle balance at home.",
            category = "Lower Body",
            difficulty = "Beginner",
            equipment = "No Equipment",
            imageRes = R.drawable.img_card_mobility,
            accentTag = "Low Impact",
            exercises = listOf(
                bodyweightSquats,
                gluteBridge,
                wideSumoSquat,
                calfRaises,
                wallSit
            )
        ),
        WorkoutRoutine(
            id = "lower_body_power",
            title = "Lower Body Power",
            subtitle = "Strengthen glutes, quads, and ankles without any gym gear.",
            category = "Lower Body",
            difficulty = "Medium",
            equipment = "No Equipment",
            imageRes = R.drawable.img_card_burn,
            accentTag = "Legs & Glutes",
            exercises = listOf(
                bodyweightSquats,
                reverseLunges,
                wallSit,
                singleLegGluteBridge,
                calfRaises,
                cossackLunge
            )
        ),
        WorkoutRoutine(
            id = "lower_body_advanced",
            title = "Explosive Legs & Balance",
            subtitle = "Pair jump squats, deep lunges, and single-leg stability for athletic power.",
            category = "Lower Body",
            difficulty = "Advanced",
            equipment = "No Equipment",
            imageRes = R.drawable.img_hero_workout,
            accentTag = "Power Legs",
            exercises = listOf(
                explosiveJumpSquats,
                reverseLunges,
                cossackLunge,
                singleLegGluteBridge,
                horseStanceHold,
                wallSit
            )
        ),
        WorkoutRoutine(
            id = "back_posture_builder",
            title = "Posture & Lower Back Shield",
            subtitle = "Relieve desk stiffness and fortify your spine, glutes, and upper back.",
            category = "Back & Posture",
            difficulty = "Beginner",
            equipment = "Mat Optional",
            imageRes = R.drawable.img_card_mobility,
            accentTag = "Posture",
            exercises = listOf(
                neckShoulderRelease,
                supermanHold,
                deadBug,
                gluteBridge,
                pelvicTiltControl,
                overheadStretch
            )
        ),
        WorkoutRoutine(
            id = "hiit_tabata_sprint",
            title = "HIIT Express Sprint",
            subtitle = "Fast-paced cardio bursts with voice-timed rest recoveries.",
            category = "HIIT",
            difficulty = "Advanced",
            equipment = "No Equipment",
            imageRes = R.drawable.img_hero_workout,
            accentTag = "Fat Burn",
            exercises = listOf(
                highKnees,
                burpees,
                mountainClimbers,
                explosiveJumpSquats,
                jumpingJacks,
                burpees
            )
        ),
        WorkoutRoutine(
            id = "evening_mobility",
            title = "Evening Mobility Reset",
            subtitle = "Unwind tight hips, shoulders, and spine before quality sleep.",
            category = "Mobility",
            difficulty = "Beginner",
            equipment = "Mat Optional",
            imageRes = R.drawable.img_card_mobility,
            accentTag = "Recovery",
            exercises = listOf(
                overheadStretch,
                gluteBridge,
                cossackLunge,
                calfRaises,
                diaphragmaticReset
            )
        ),
        WorkoutRoutine(
            id = "calisthenics_foundations",
            title = "Calisthenics Foundations",
            subtitle = "Build pure bodyweight pushing strength, overhead control, and core tension.",
            category = "Calisthenics",
            difficulty = "Medium",
            equipment = "No Equipment",
            imageRes = R.drawable.img_card_burn,
            accentTag = "Bodyweight",
            exercises = listOf(
                pikePushUps,
                diamondPushUps,
                hollowBodyHold,
                bodyweightSquats,
                wallSit,
                forearmPlank
            )
        ),
        WorkoutRoutine(
            id = "calisthenics_power_flow",
            title = "Calisthenics Power Flow",
            subtitle = "High-discipline strength endurance pairing explosive reps with strict holds.",
            category = "Calisthenics",
            difficulty = "Advanced",
            equipment = "No Equipment",
            imageRes = R.drawable.img_hero_workout,
            accentTag = "Strength",
            exercises = listOf(
                archerPushUps,
                declinePikeHold,
                shoulderTaps,
                hollowBodyHold,
                burpees,
                mountainClimbers
            )
        ),
        WorkoutRoutine(
            id = "kungfu_changquan",
            title = "Kung Fu: Long Fist (Changquan)",
            subtitle = "Traditional Northern Long Fist conditioning: rooted stances, palm power, and crisp kicks.",
            category = "Kung Fu",
            difficulty = "Medium",
            equipment = "No Equipment",
            imageRes = R.drawable.img_card_burn,
            accentTag = "Long Fist",
            exercises = listOf(
                overheadStretch,
                horseStanceHold,
                bowStancePalmStrike,
                longFistSnapKick,
                craneBalanceFocus,
                forearmPlank
            )
        ),
        WorkoutRoutine(
            id = "kungfu_stance_power",
            title = "Kung Fu: Stance & Power",
            subtitle = "Forge iron legs, rotational speed, and calm mental focus through martial drills.",
            category = "Kung Fu",
            difficulty = "Advanced",
            equipment = "No Equipment",
            imageRes = R.drawable.img_hero_workout,
            accentTag = "Martial Art",
            exercises = listOf(
                horseStanceHold,
                dragonTwistFlow,
                longFistSnapKick,
                diamondPushUps,
                bowStancePalmStrike,
                highKnees
            )
        ),
        WorkoutRoutine(
            id = "shadowboxing_cardio",
            title = "Shadowboxing Cardio",
            subtitle = "Fast footwork, sharp jab-cross rounds, and high-calorie conditioning at home.",
            category = "HIIT",
            difficulty = "Medium",
            equipment = "No Equipment",
            imageRes = R.drawable.img_card_burn,
            accentTag = "Striking",
            exercises = listOf(
                jumpingJacks,
                jabCrossCombo,
                highKnees,
                mountainClimbers,
                burpees,
                dragonTwistFlow
            )
        ),
        WorkoutRoutine(
            id = "tai_chi_flow",
            title = "Morning Tai Chi Flow",
            subtitle = "Grounded breathing, slow stance control, and joint opening for clear focus.",
            category = "Mobility",
            difficulty = "Beginner",
            equipment = "No Equipment",
            imageRes = R.drawable.img_card_mobility,
            accentTag = "Balance",
            exercises = listOf(
                overheadStretch,
                slowHorseBreath,
                craneBalanceFocus,
                gluteBridge,
                calfRaises,
                diaphragmaticReset
            )
        )
    )

    private val warmupArmCircles = Exercise(
        id = "warmup_arm_circles",
        name = "Arm Circles & Shoulder Rolls",
        targetMuscles = "Warm-Up · Shoulders · Wrists",
        durationSeconds = 25,
        restAfterSeconds = WARM_UP_REST_SECONDS,
        caloriesEstimate = 5,
        repsHint = "Smooth circles",
        coachingCue = "Roll arms forward then backward in wide, relaxed circles to lubricate your shoulders.",
        formSteps = listOf(
            "Stand tall with feet hip-width apart and neck relaxed.",
            "Extend arms out to the sides and draw small to wide circles.",
            "Switch direction halfway through while breathing steadily."
        ),
        animationType = DemoAnimationType.ARM_CIRCLES,
        videoSearchQuery = "arm circles shoulder rolls warmup exercise"
    )

    private val warmupTorsoTwists = Exercise(
        id = "warmup_torso_twists",
        name = "Hip Circles & Torso Twists",
        targetMuscles = "Warm-Up · Spine · Hips",
        durationSeconds = 25,
        restAfterSeconds = WARM_UP_REST_SECONDS,
        caloriesEstimate = 5,
        repsHint = "Easy rotation",
        coachingCue = "Keep your knees soft and pivot gently side to side to awaken your spine and hips.",
        formSteps = listOf(
            "Stand wider than hips with arms relaxed across chest or elbows wide.",
            "Rotate torso softly left and right, letting the back heel lift slightly.",
            "Keep breaths deep and movement smooth with zero forcing."
        ),
        animationType = DemoAnimationType.TORSO_TWIST,
        videoSearchQuery = "standing torso twists hip circles dynamic warmup"
    )

    private val warmupLightMarch = Exercise(
        id = "warmup_light_march",
        name = "Brisk Marching in Place",
        targetMuscles = "Warm-Up · Heart Rate · Legs",
        durationSeconds = 30,
        restAfterSeconds = WARM_UP_REST_SECONDS,
        caloriesEstimate = 7,
        repsHint = "Light cadence",
        coachingCue = "Lift knees smoothly and swing opposite arms to raise circulation before training.",
        formSteps = listOf(
            "Stand tall with shoulders relaxed and core lightly braced.",
            "March briskly in place, landing softly on the mid-foot.",
            "Pump arms naturally to warm up your whole body."
        ),
        animationType = DemoAnimationType.HIGH_KNEE,
        videoSearchQuery = "marching in place light cardio warmup"
    )

    private val warmupLegSwings = Exercise(
        id = "warmup_leg_swings",
        name = "Dynamic Leg Swings",
        targetMuscles = "Warm-Up · Hip Flexors · Hamstrings",
        durationSeconds = 30,
        restAfterSeconds = WARM_UP_REST_SECONDS,
        caloriesEstimate = 7,
        repsHint = "Controlled swings",
        coachingCue = "Keep your torso upright and swing each leg lightly to prepare for kicks and stances.",
        formSteps = listOf(
            "Balance lightly near a wall or with arms wide in martial guard.",
            "Swing one leg smoothly forward and back without rounding your spine.",
            "Switch legs halfway with steady, relaxed breathing."
        ),
        animationType = DemoAnimationType.MARTIAL_KICK,
        videoSearchQuery = "dynamic leg swings kung fu warmup tutorial"
    )

    private val warmupOverheadWake = Exercise(
        id = "warmup_overhead_wake",
        name = "Overhead Reach & Side Open",
        targetMuscles = "Warm-Up · Back · Breathing",
        durationSeconds = 25,
        restAfterSeconds = WARM_UP_REST_SECONDS,
        caloriesEstimate = 4,
        repsHint = "Deep nasal breaths",
        coachingCue = "Inhale tall overhead and lean gently left and right to open your ribs and back.",
        formSteps = listOf(
            "Stand grounded with feet hip-width apart.",
            "Reach both arms overhead while inhaling through your nose.",
            "Gently tilt side to side on slow, smooth exhales."
        ),
        animationType = DemoAnimationType.STRETCH,
        videoSearchQuery = "overhead side bend dynamic warmup stretch"
    )

    private val warmupAnkleWristPrep = Exercise(
        id = "warmup_ankle_wrist_prep",
        name = "Calves, Ankles & Wrist Wake-Up",
        targetMuscles = "Warm-Up · Joints · Balance",
        durationSeconds = 25,
        restAfterSeconds = WARM_UP_REST_SECONDS,
        caloriesEstimate = 4,
        repsHint = "Easy bounce",
        coachingCue = "Rise lightly onto the balls of your feet while circling wrists to prep joints for bodyweight load.",
        formSteps = listOf(
            "Stand tall and circle both wrists gently in each direction.",
            "Press softly onto the balls of your feet and lower slowly.",
            "Keep ankles steady and posture lifted throughout."
        ),
        animationType = DemoAnimationType.CALF_RAISE,
        videoSearchQuery = "ankle and wrist warmup mobility before calisthenics"
    )

    private val warmupBreathOpen = Exercise(
        id = "warmup_breath_open",
        name = "Rib Expansion Breathing",
        targetMuscles = "Warm-Up · Diaphragm · Focus",
        durationSeconds = 25,
        restAfterSeconds = WARM_UP_REST_SECONDS,
        caloriesEstimate = 3,
        repsHint = "3 slow breaths",
        coachingCue = "Expand your ribs wide on a nasal inhale and let your belly soften before starting your session.",
        formSteps = listOf(
            "Sit or stand tall with relaxed shoulders.",
            "Inhale calmly for 4 seconds feeling ribs expand outward.",
            "Exhale completely for 6 seconds to settle your focus."
        ),
        animationType = DemoAnimationType.BREATH_FOCUS,
        videoSearchQuery = "rib cage diaphragmatic breathing warmup"
    )

    fun warmUpForCategory(category: String): List<Exercise> = when (category) {
        "Recovery" -> listOf(warmupBreathOpen, warmupOverheadWake)
        "Tendon & Joints" -> listOf(warmupAnkleWristPrep, warmupBreathOpen, warmupOverheadWake)
        "Kung Fu" -> listOf(warmupArmCircles, warmupTorsoTwists, warmupLegSwings)
        "Calisthenics", "Upper Body" -> listOf(warmupAnkleWristPrep, warmupArmCircles, warmupTorsoTwists)
        "Vacuum Belly", "Focus" -> listOf(warmupBreathOpen, warmupOverheadWake)
        "Back & Posture", "Mobility", "Core" -> listOf(warmupOverheadWake, warmupArmCircles, warmupTorsoTwists)
        else -> listOf(warmupArmCircles, warmupTorsoTwists, warmupLightMarch)
    }

    fun imageForCategory(category: String): Int = when (category) {
        "Recovery", "Tendon & Joints", "Vacuum Belly", "Focus", "Mobility", "Back & Posture" -> R.drawable.img_card_mobility
        "HIIT", "Calisthenics", "Upper Body", "Kung Fu" -> R.drawable.img_hero_workout
        else -> R.drawable.img_card_burn
    }

    /**
     * Organized master index of every unique exercise with its focus group, primary category,
     * and entry difficulty level. Derived from routines so there is a single source of truth.
     */
    val organizedExercises: List<ExerciseEntry> by lazy {
        val difficultyRank = mapOf("Beginner" to 0, "Medium" to 1, "Advanced" to 2)
        val bestMeta = HashMap<String, Pair<String, String>>()
        for (routine in routines) {
            for (ex in routine.exercises) {
                val existing = bestMeta[ex.id]
                if (existing == null) {
                    bestMeta[ex.id] = routine.category to routine.difficulty
                } else {
                    val prevRank = difficultyRank[existing.second] ?: 1
                    val currRank = difficultyRank[routine.difficulty] ?: 1
                    if (currRank < prevRank) {
                        bestMeta[ex.id] = routine.category to routine.difficulty
                    }
                }
            }
        }
        val categoryOrder = categories.withIndex().associate { (idx, name) -> name to idx }
        allExercises.map { ex ->
            val (category, level) = bestMeta[ex.id] ?: ("Full Body" to "Medium")
            ExerciseEntry(
                exercise = ex,
                group = categoryGroupFor(category),
                category = category,
                difficulty = level
            )
        }.sortedWith(
            compareBy(
                { categoryOrder[it.category] ?: 99 },
                { difficultyRank[it.difficulty] ?: 1 },
                { it.exercise.name }
            )
        )
    }

    fun singleExerciseRoutine(entry: ExerciseEntry): WorkoutRoutine =
        WorkoutRoutine(
            id = "single_${entry.exercise.id}",
            title = entry.exercise.name,
            subtitle = "${entry.exercise.targetMuscles} · Focused drill",
            category = entry.category,
            difficulty = entry.difficulty,
            equipment = "No Equipment",
            imageRes = imageForCategory(entry.category),
            accentTag = "Single Drill",
            exercises = listOf(entry.exercise)
        )

    private val routineMap: Map<String, WorkoutRoutine> by lazy {
        routines.associateBy { it.id }
    }

    private val exerciseMap: Map<String, Exercise> by lazy {
        allExercises.associateBy { it.id }
    }

    fun routineByIdOrNull(id: String): WorkoutRoutine? = routineMap[id]

    fun routineById(id: String): WorkoutRoutine =
        routineMap[id] ?: routines.first()

    fun exerciseById(id: String): Exercise? = exerciseMap[id]
}
