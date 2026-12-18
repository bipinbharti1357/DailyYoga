package com.example.dailyyoga.data.local.database

import com.example.dailyyoga.core.model.Difficulty
import com.example.dailyyoga.data.local.entity.YogaCategoryEntity
import com.example.dailyyoga.data.local.entity.YogaExerciseEntity
import com.example.dailyyoga.data.local.entity.joinLines
import com.example.dailyyoga.domain.model.BundledImage
import com.example.dailyyoga.domain.model.YouTube

/**
 * Initial content for the workout categories, inserted by [YogaWorkoutSeeder].
 *
 * IDs are fixed so seeding is idempotent: re-running it can never duplicate rows.
 * To add a category later, append it here with new, unused IDs (next: category 5, exercises 501+).
 *
 * Images are bundled (one per exercise). Most are the app's own illustrations in res/drawable.
 * Where a properly licensed photo of the exercise exists (Wikimedia Commons, Flickr), it is used
 * instead (res/drawable-nodpi/photo_*.webp) with the attribution its licence requires.
 * Every video is a public YouTube tutorial whose ID was verified to exist; the publishing channel
 * is noted beside each one.
 *
 * Bump [CONTENT_VERSION] whenever this content changes so existing installs receive the update.
 */
object YogaWorkoutSeedData {

    /**
     * 1: initial content. 2: licensed photos for Jumping Jack, Standard Push-Up and Incline Push-Up.
     * 3: licensed photo for Star Jump. 4: Surya Namaskar category.
     */
    const val CONTENT_VERSION = 4

    const val STICK_CATEGORY_ID = 1L
    const val CARDIO_CATEGORY_ID = 2L
    const val PUSH_UP_CATEGORY_ID = 3L
    const val SURYA_NAMASKAR_CATEGORY_ID = 4L

    val categories: List<YogaCategoryEntity> = listOf(
        YogaCategoryEntity(
            id = STICK_CATEGORY_ID,
            name = "Yoga with Stick",
            description = "Mobility and stretching moves that use a yoga stick, dowel or broom handle to guide your alignment.",
            imageUrl = BundledImage.uri("category_yoga_with_stick"),
        ),
        YogaCategoryEntity(
            id = CARDIO_CATEGORY_ID,
            name = "Cardio / Jumping Jack",
            description = "Rhythmic jumping-jack variations that raise your heart rate, from low-impact steps to explosive star jumps.",
            imageUrl = BundledImage.uri("category_cardio_jumping_jack"),
        ),
        YogaCategoryEntity(
            id = PUSH_UP_CATEGORY_ID,
            name = "Push-Up Workout",
            description = "Push-up variations that build chest, shoulder, triceps and core strength, from beginner to advanced.",
            imageUrl = BundledImage.uri("category_push_up_workout"),
        ),
        YogaCategoryEntity(
            id = SURYA_NAMASKAR_CATEGORY_ID,
            name = "Surya Namaskar (Sun Salutation)",
            description = "The classic flowing sequence of 12 steps and 8 poses, each linked to a breath. Learn every pose, then practise complete rounds.",
            imageUrl = BundledImage.uri("category_surya_namaskar"),
        ),
    )

    val exercises: List<YogaExerciseEntity> = listOf(
        // ---------------------------------------------------------------- Yoga with Stick
        exercise(
            id = 101, categoryId = STICK_CATEGORY_ID, order = 0,
            name = "Stick Shoulder Rotation",
            image = "workout_stick_shoulder_rotation",
            videoId = "l5I_E0_My5s", // HomeWODs: "Shoulder Pass Through"
            difficulty = Difficulty.BEGINNER, durationSeconds = 45, repetitions = 10, caloriesPerMinute = 3.0,
            description = "Carry a stick from in front of your hips, over your head and behind your back with straight arms to mobilise the shoulders.",
            instructions = listOf(
                "Stand tall with feet hip-width apart. Hold the stick in front of your thighs with a wide overhand grip, about twice shoulder width.",
                "Brace your core and keep your ribs down.",
                "With straight elbows, slowly raise the stick in front of you and over your head.",
                "Continue the arc until the stick is behind you near your lower back, only as far as is comfortable.",
                "Reverse the movement to bring the stick back to the front. That is one repetition.",
            ),
            benefits = listOf(
                "Improves shoulder mobility and range of motion",
                "Opens the chest and counteracts a hunched posture",
                "Warms up the shoulders before upper-body training",
            ),
            safetyTips = listOf(
                "Widen your grip if you have to bend your elbows or shrug to get the stick over.",
                "Move slowly and never force the stick behind you.",
                "Stop if you feel pinching or sharp pain in the shoulder.",
            ),
        ),
        exercise(
            id = 102, categoryId = STICK_CATEGORY_ID, order = 1,
            name = "Stick Side Bend",
            image = "workout_stick_side_bend",
            videoId = "KqX4TqEAKjE", // Athletic Intelligence: "Stick Side Bend"
            difficulty = Difficulty.BEGINNER, durationSeconds = 40, repetitions = 8, caloriesPerMinute = 3.0,
            description = "Hold a stick overhead and lean to each side to stretch your obliques, lats and the whole side of your body.",
            instructions = listOf(
                "Stand with feet slightly wider than hip-width. Hold the stick overhead with straight arms, hands wider than your shoulders.",
                "Lengthen up through your spine.",
                "Lean slowly to the left, keeping your hips centred and both feet on the floor.",
                "Pause for one breath when you feel a stretch along your right side.",
                "Return to centre with control, then repeat to the right. Count 8 repetitions per side.",
            ),
            benefits = listOf(
                "Stretches the side body, obliques and lats",
                "Improves side-to-side spine mobility",
                "Encourages deep breathing into the ribs",
            ),
            safetyTips = listOf(
                "Bend straight to the side. Don't twist or lean forward.",
                "Keep your knees soft rather than locked.",
                "Reduce the range if you feel pain in your lower back.",
            ),
        ),
        exercise(
            id = 103, categoryId = STICK_CATEGORY_ID, order = 2,
            name = "Stick Overhead Stretch",
            image = "workout_stick_overhead_stretch",
            videoId = "5NLPZw3-OIs", // Canadian Chiropractic Guideline Initiative: "Mobility - Broomstick mobility"
            difficulty = Difficulty.BEGINNER, durationSeconds = 30, repetitions = 8, caloriesPerMinute = 2.5,
            description = "Lift the stick from your thighs to straight overhead and reach tall to lengthen your whole body.",
            instructions = listOf(
                "Stand tall and hold the stick in front of your thighs, hands shoulder-width apart, palms down.",
                "Breathe in and raise the stick in front of you until your arms are straight overhead.",
                "Press the stick up toward the ceiling, keeping your ribs down and your upper arms beside your ears.",
                "Hold for two or three breaths, then breathe out and lower the stick slowly.",
            ),
            benefits = listOf(
                "Stretches the shoulders, chest and upper back",
                "Encourages upright posture",
                "Makes a gentle whole-body warm-up",
            ),
            safetyTips = listOf(
                "Don't arch your lower back to get the stick higher.",
                "Keep your neck relaxed and your shoulders away from your ears.",
                "Skip the overhead hold if it causes shoulder pain.",
            ),
        ),
        exercise(
            id = 104, categoryId = STICK_CATEGORY_ID, order = 3,
            name = "Stick Back Stretch",
            image = "workout_stick_back_stretch",
            videoId = "2Ep8xOnFxEc", // PBS Wisconsin: "Broomstick Stretches for Shoulders, Back & Hips"
            difficulty = Difficulty.BEGINNER, durationSeconds = 30, repetitions = 8, caloriesPerMinute = 2.5,
            description = "Hold the stick behind your back and lift it away from your body to open your chest and stretch the front of your shoulders.",
            instructions = listOf(
                "Stand tall and hold the stick behind your back at hip level, hands about shoulder-width apart, palms facing back.",
                "Squeeze your shoulder blades together and lift your chest.",
                "Keeping your arms straight, slowly raise the stick away from your back as far as is comfortable.",
                "Hold for two breaths, then lower the stick with control.",
            ),
            benefits = listOf(
                "Opens the chest and the front of the shoulders",
                "Strengthens the upper-back muscles that support posture",
                "Relieves stiffness from long periods of sitting",
            ),
            safetyTips = listOf(
                "Start with a small movement and increase it gradually.",
                "Don't lean forward to lift the stick higher.",
                "Stop if you feel pain at the front of the shoulder.",
            ),
        ),
        exercise(
            id = 105, categoryId = STICK_CATEGORY_ID, order = 4,
            name = "Stick Forward Bend",
            image = "workout_stick_forward_bend",
            videoId = "45DQiwq4oKk", // Tangelo Health: "How To Do A Hip Hinge w/ A Dowel"
            difficulty = Difficulty.INTERMEDIATE, durationSeconds = 40, repetitions = 10, caloriesPerMinute = 3.5,
            description = "Hinge forward from your hips with a stick along your spine to learn a safe, flat-back forward bend.",
            instructions = listOf(
                "Hold the stick upright along your back, one hand behind your neck and the other at your lower back.",
                "Make sure the stick touches the back of your head, your upper back and your tailbone.",
                "Soften your knees and push your hips back, folding forward from the hips.",
                "Keep all three points touching the stick as you lower your chest, until you feel a stretch in your hamstrings.",
                "Squeeze your glutes to stand back up tall.",
            ),
            benefits = listOf(
                "Teaches the neutral-spine hip hinge used for lifting and daily life",
                "Stretches the hamstrings",
                "Strengthens the glutes and back muscles",
            ),
            safetyTips = listOf(
                "If the stick leaves your head or tailbone, your back is rounding, so don't bend as far.",
                "Keep your weight in your heels and mid-foot.",
                "Avoid this exercise during a flare-up of low-back pain.",
            ),
        ),

        // ---------------------------------------------------------------- Cardio / Jumping Jack
        exercise(
            id = 201, categoryId = CARDIO_CATEGORY_ID, order = 0,
            name = "Jumping Jack",
            image = "photo_jumping_jack",
            credit = Credit(
                text = "Frame from “Performing jumping jacks near the ocean” by THE BODY GUIDE, CC BY 3.0, " +
                    "via Wikimedia Commons. Cropped; background extended at the sides.",
                sourceUrl = "https://commons.wikimedia.org/wiki/File:Performing_jumping_jacks_near_the_ocean-2yKNwBzs3eU.webm",
                licenseUrl = "https://creativecommons.org/licenses/by/3.0/",
            ),
            videoId = "uLVt6u15L98", // NASM: "How to do a Jumping Jack | Proper Form & Technique"
            difficulty = Difficulty.BEGINNER, durationSeconds = 45, repetitions = 30, caloriesPerMinute = 8.0,
            description = "The classic full-body cardio move: jump your feet out while raising your arms overhead, then jump back.",
            instructions = listOf(
                "Stand tall with your feet together and arms by your sides.",
                "Jump your feet out wider than hip-width while swinging your arms out and up overhead.",
                "Jump back to the start, lowering your arms to your sides.",
                "Land softly on the balls of your feet and keep a steady rhythm.",
            ),
            benefits = listOf(
                "Raises your heart rate and improves cardiovascular fitness",
                "Warms up the whole body",
                "Builds coordination and lower-leg endurance",
            ),
            safetyTips = listOf(
                "Land softly with your knees slightly bent.",
                "Wear supportive shoes on a non-slip surface.",
                "Choose the low-impact version if you have knee, ankle or pelvic-floor concerns.",
            ),
        ),
        exercise(
            id = 202, categoryId = CARDIO_CATEGORY_ID, order = 1,
            name = "Cross Jack",
            image = "workout_cross_jack",
            videoId = "zuwyz8p61BI", // UCLA Recreation: "Cross Jacks"
            difficulty = Difficulty.INTERMEDIATE, durationSeconds = 40, repetitions = 24, caloriesPerMinute = 8.5,
            description = "A jumping-jack variation where your arms and legs cross in front of your body on every jump.",
            instructions = listOf(
                "Start with your feet wide and arms stretched out to the sides at shoulder height.",
                "Jump and cross your arms in front of your body while crossing one foot in front of the other.",
                "Jump back out to the wide start position.",
                "On the next jump, switch which arm and foot cross on top.",
            ),
            benefits = listOf(
                "Raises your heart rate quickly",
                "Works the inner and outer thighs",
                "Challenges coordination",
            ),
            safetyTips = listOf(
                "Keep the cross small at first so you don't trip.",
                "Land softly on the balls of your feet.",
                "Clear the space around you before you start.",
            ),
        ),
        exercise(
            id = 203, categoryId = CARDIO_CATEGORY_ID, order = 2,
            name = "Low Impact Jumping Jack",
            image = "workout_low_impact_jumping_jack",
            videoId = "88By_8Rd7mM", // WeShape: "Beginner Low Impact Jumping Jacks"
            difficulty = Difficulty.BEGINNER, durationSeconds = 45, repetitions = 20, caloriesPerMinute = 5.0,
            description = "A joint-friendly jumping jack: step one foot out at a time while raising your arms, with no jumping.",
            instructions = listOf(
                "Stand with your feet together and arms by your sides.",
                "Step your right foot out to the side while sweeping both arms overhead.",
                "Step your right foot back in as you lower your arms.",
                "Repeat to the left and keep alternating at a brisk pace.",
            ),
            benefits = listOf(
                "Raises your heart rate without any jumping",
                "Gentle on the knees, ankles and pelvic floor",
                "Ideal for beginners and warm-ups",
            ),
            safetyTips = listOf(
                "Keep your weight centred over your standing leg.",
                "Move at a pace where you can still talk.",
                "Raise your arms only to shoulder height if reaching overhead is uncomfortable.",
            ),
        ),
        exercise(
            id = 204, categoryId = CARDIO_CATEGORY_ID, order = 3,
            name = "Half Jumping Jack",
            image = "workout_half_jumping_jack",
            videoId = "aZ5f351RRdg", // U.S. Army Holistic Health and Fitness: "Conditioning Drill 2 Exercise 3 - Half Jack"
            difficulty = Difficulty.BEGINNER, durationSeconds = 40, repetitions = 30, caloriesPerMinute = 6.5,
            description = "A jumping jack with your arms raised only to shoulder height, which is easier on the shoulders.",
            instructions = listOf(
                "Stand with your feet together and arms by your sides.",
                "Jump your feet out while raising straight arms out to the sides, up to shoulder height.",
                "Jump back in, lowering your arms.",
                "Keep the movement light and rhythmic.",
            ),
            benefits = listOf(
                "Builds cardio endurance",
                "Easier on the shoulders than full jumping jacks",
                "Strengthens the calves and shoulders",
            ),
            safetyTips = listOf(
                "Don't swing your arms above shoulder height.",
                "Land softly through the balls of your feet.",
                "Keep your core engaged throughout.",
            ),
        ),
        exercise(
            id = 205, categoryId = CARDIO_CATEGORY_ID, order = 4,
            name = "Star Jump",
            image = "photo_star_jump",
            credit = Credit(
                text = "“Woman doing star jump in full country attire” by Rydale Clothing, CC BY 2.0, " +
                    "via Flickr. Cropped and resized.",
                sourceUrl = "https://www.flickr.com/photos/182435424@N02/48232413172",
                licenseUrl = "https://creativecommons.org/licenses/by/2.0/",
            ),
            videoId = "4O-LejzLmDs", // Runna: "Full Star Jumps Tutorial - Proper Form and Technique"
            difficulty = Difficulty.ADVANCED, durationSeconds = 30, repetitions = 12, caloriesPerMinute = 10.0,
            description = "An explosive jump from a squat into a star shape, with your arms and legs spread wide.",
            instructions = listOf(
                "Stand with your feet hip-width apart, then sink into a quarter squat with your arms low.",
                "Explode upward, spreading your arms and legs into a wide X shape in the air.",
                "Bring your legs back together before you land.",
                "Land softly in a squat and go straight into the next jump.",
            ),
            benefits = listOf(
                "Develops explosive leg power",
                "Raises your heart rate rapidly",
                "Engages the core and shoulders",
            ),
            safetyTips = listOf(
                "Get comfortable with regular jumping jacks first.",
                "Always land with soft knees that point over your toes.",
                "Rest between repetitions if your landings become heavy or uncontrolled.",
            ),
        ),

        // ---------------------------------------------------------------- Push-Up Workout
        exercise(
            id = 301, categoryId = PUSH_UP_CATEGORY_ID, order = 0,
            name = "Standard Push-Up",
            image = "photo_standard_push_up",
            credit = Credit(
                text = "“26th STS CC Maj. Michael Jensen push-ups” by Eboni Reece, U.S. Air Force. Public domain, " +
                    "via Wikimedia Commons. Cropped. Use does not imply endorsement by the U.S. Air Force.",
                sourceUrl = "https://commons.wikimedia.org/wiki/File:26th_STS_CC_Maj._Michael_Jensen_push-ups.jpg",
                licenseUrl = null,
            ),
            videoId = "WDIpL0pjun0", // NASM: "How to do a Push-Up | Proper Form & Technique"
            difficulty = Difficulty.INTERMEDIATE, durationSeconds = 40, repetitions = 10, caloriesPerMinute = 7.0,
            description = "Lower and raise your body from a straight-arm plank to build your chest, shoulders, triceps and core.",
            instructions = listOf(
                "Start in a high plank with your hands directly under your shoulders, slightly wider than shoulder-width.",
                "Brace your core and squeeze your glutes so your body forms a straight line from head to heels.",
                "Bend your elbows to about 45 degrees from your body and lower your chest toward the floor.",
                "Push the floor away to return to the plank.",
            ),
            benefits = listOf(
                "Builds upper-body pushing strength",
                "Strengthens the core",
                "Needs no equipment",
            ),
            safetyTips = listOf(
                "Don't let your hips sag or pike up.",
                "Keep your neck neutral, looking slightly ahead of your hands.",
                "Switch to knee or incline push-ups if your form breaks down.",
            ),
        ),
        exercise(
            id = 302, categoryId = PUSH_UP_CATEGORY_ID, order = 1,
            name = "Knee Push-Up",
            image = "workout_knee_push_up",
            videoId = "WcHtt6zT3Go", // Mayo Clinic: "Wellness Wednesday: Give yourself 10 knee push-ups"
            difficulty = Difficulty.BEGINNER, durationSeconds = 40, repetitions = 10, caloriesPerMinute = 5.0,
            description = "A push-up with your knees on the floor, which reduces the load while you build strength.",
            instructions = listOf(
                "Start on your hands and knees with your hands slightly wider than your shoulders.",
                "Walk your hands forward until your body forms a straight line from head to knees.",
                "Lower your chest toward the floor with your elbows at about 45 degrees.",
                "Press back up to the start.",
            ),
            benefits = listOf(
                "Builds strength toward full push-ups",
                "Works the chest, shoulders and triceps",
                "Easier on the wrists and lower back",
            ),
            safetyTips = listOf(
                "Use a folded mat or towel under your knees.",
                "Keep your hips in line with your shoulders rather than sticking your bottom up.",
                "Don't flare your elbows straight out to the sides.",
            ),
        ),
        exercise(
            id = 303, categoryId = PUSH_UP_CATEGORY_ID, order = 2,
            name = "Wide Grip Push-Up",
            image = "workout_wide_grip_push_up",
            videoId = "m3FTgWtJsFE", // Nuffield Health: "How To Wide-Hands Pushup"
            difficulty = Difficulty.INTERMEDIATE, durationSeconds = 40, repetitions = 10, caloriesPerMinute = 7.0,
            description = "A push-up with your hands wider than your shoulders to put more emphasis on the chest.",
            instructions = listOf(
                "Start in a high plank with your hands about one and a half times shoulder-width apart.",
                "Turn your fingers slightly outward and brace your core.",
                "Lower your chest toward the floor between your hands.",
                "Press back up, keeping your body in one straight line.",
            ),
            benefits = listOf(
                "Puts extra emphasis on the chest muscles",
                "Strengthens the shoulders and core",
                "Adds variety to push-up training",
            ),
            safetyTips = listOf(
                "Don't place your hands so wide that your shoulders hurt.",
                "Lower only as far as you can control.",
                "Avoid this variation if you have shoulder impingement.",
            ),
        ),
        exercise(
            id = 304, categoryId = PUSH_UP_CATEGORY_ID, order = 3,
            name = "Incline Push-Up",
            image = "photo_incline_push_up",
            credit = Credit(
                text = "“Civilian push-up” by Herzi Pinki, CC BY-SA 4.0, via Wikimedia Commons. " +
                    "Cropped and resized; this adapted image is shared under CC BY-SA 4.0.",
                sourceUrl = "https://commons.wikimedia.org/wiki/File:Civilian_push-up.jpg",
                licenseUrl = "https://creativecommons.org/licenses/by-sa/4.0/",
            ),
            videoId = "yAbg3_pJKvw", // PureGym: "How To Do An Incline Push Up"
            difficulty = Difficulty.BEGINNER, durationSeconds = 40, repetitions = 12, caloriesPerMinute = 4.5,
            description = "A push-up with your hands on a bench, step or sturdy table, which makes it easier than a floor push-up.",
            instructions = listOf(
                "Place your hands on a stable raised surface, slightly wider than shoulder-width.",
                "Walk your feet back until your body forms a straight line.",
                "Bend your elbows to lower your chest toward the edge.",
                "Push back up to straight arms.",
            ),
            benefits = listOf(
                "A great first step toward floor push-ups",
                "Builds chest, shoulder and triceps strength",
                "Puts less load on the wrists and shoulders",
            ),
            safetyTips = listOf(
                "Use a surface that will not slide or tip over.",
                "The higher the surface, the easier the exercise.",
                "Keep your core engaged so your hips don't sag.",
            ),
        ),
        exercise(
            id = 305, categoryId = PUSH_UP_CATEGORY_ID, order = 4,
            name = "Diamond Push-Up",
            image = "workout_diamond_push_up",
            videoId = "J0DnG1_S92I", // ScottHermanFitness: "How To: Diamond Push-Up"
            difficulty = Difficulty.ADVANCED, durationSeconds = 30, repetitions = 8, caloriesPerMinute = 7.5,
            description = "A narrow push-up with your hands together in a diamond shape, targeting the triceps.",
            instructions = listOf(
                "Start in a high plank and place your hands together under your chest, thumbs and index fingers touching to form a diamond.",
                "Keep your feet hip-width apart for balance and brace your core.",
                "Lower your chest toward your hands, keeping your elbows close to your sides.",
                "Press back up to straight arms.",
            ),
            benefits = listOf(
                "Strongly targets the triceps",
                "Builds inner-chest and shoulder strength",
                "Improves core stability",
            ),
            safetyTips = listOf(
                "This variation is hard on the wrists, so warm them up first.",
                "Drop to your knees if you can't keep your body straight.",
                "Stop if you feel pain in your elbows.",
            ),
        ),

        // ---------------------------------------------------------------- Surya Namaskar
        // The 12 steps use 8 distinct poses; steps 9-12 repeat steps 4, 3, 2 and 1 on the way back.
        // Each pose is one exercise (with its step numbers), and the last one is the complete round.
        exercise(
            id = 401, categoryId = SURYA_NAMASKAR_CATEGORY_ID, order = 0,
            name = "Prayer Pose (Pranamasana)",
            image = "workout_surya_prayer_pose",
            videoId = "CAr8srCvp7U", // Forestri Health: "How To Do Prayer Pose ... (Pranamasana)"
            difficulty = Difficulty.BEGINNER, durationSeconds = 30, repetitions = 3, caloriesPerMinute = 1.5,
            description = "Steps 1 and 12 of Surya Namaskar. Stand tall with palms together at your chest to centre yourself before and after each round. Breathe out.",
            instructions = listOf(
                "Stand at the front of your mat with feet together or hip-width apart, weight spread evenly over both feet.",
                "Lengthen your spine, relax your shoulders and soften your face.",
                "Breathing in, lift both arms out to the sides.",
                "Breathing out, bring your palms together in front of your chest, thumbs lightly touching the breastbone.",
                "Hold for 5 calm breaths. Repeat 3 times when practising the pose on its own.",
            ),
            benefits = listOf(
                "Settles the breath and focuses attention before the sequence",
                "Encourages balanced, upright posture",
                "Brings a calm end to each round",
            ),
            safetyTips = listOf(
                "Stand with feet hip-width apart if balancing with feet together is difficult.",
                "Keep your knees soft rather than locked.",
            ),
        ),
        exercise(
            id = 402, categoryId = SURYA_NAMASKAR_CATEGORY_ID, order = 1,
            name = "Raised Arms Pose (Hasta Uttanasana)",
            image = "workout_surya_raised_arms_pose",
            videoId = "_sFo1Tap3EU", // Bodhi School of Yoga: "How to do Hastha Uttanasana | Raised Arms Pose"
            difficulty = Difficulty.BEGINNER, durationSeconds = 20, repetitions = 3, caloriesPerMinute = 2.0,
            description = "Steps 2 and 11 of Surya Namaskar. Breathe in as you sweep your arms overhead and gently arch back to stretch the whole front of your body.",
            instructions = listOf(
                "Start in Prayer Pose with your feet firmly grounded.",
                "Breathing in, sweep your arms up and overhead, upper arms close to your ears.",
                "Lift your chest and lean back slightly from the upper back, pushing your hips a little forward.",
                "Keep your gaze between your hands or toward the ceiling, without straining your neck.",
                "Hold for 2 or 3 breaths, then breathe out and lower your arms. Repeat 3 times.",
            ),
            benefits = listOf(
                "Stretches the abdomen, chest and shoulders",
                "Opens the chest for fuller breathing",
                "Mobilises the upper back",
            ),
            safetyTips = listOf(
                "Arch only a little and keep the bend in your upper back, not your lower back.",
                "Keep your arms shoulder-width apart if you have shoulder discomfort.",
                "Avoid leaning back if you feel dizzy, and keep your head in line with your arms.",
            ),
        ),
        exercise(
            id = 403, categoryId = SURYA_NAMASKAR_CATEGORY_ID, order = 2,
            name = "Hand to Foot Pose (Hasta Padasana)",
            image = "workout_surya_hand_to_foot_pose",
            videoId = "TBg5p2X2foA", // The Yoga Institute: "How to do HastaPadasana"
            difficulty = Difficulty.BEGINNER, durationSeconds = 30, repetitions = 3, caloriesPerMinute = 2.5,
            description = "Steps 3 and 10 of Surya Namaskar. Breathe out as you fold forward from the hips and bring your hands down beside your feet.",
            instructions = listOf(
                "From Raised Arms Pose, breathe out and fold forward from your hips, keeping your spine long.",
                "Bring your hands down to the floor beside your feet, or to your shins.",
                "Let your head and neck relax toward your knees.",
                "Bend your knees as much as you need to keep your palms on the floor.",
                "Hold for 3 to 5 breaths, then breathe in and roll up slowly. Repeat 3 times.",
            ),
            benefits = listOf(
                "Stretches the hamstrings, calves and back",
                "Mobilises the hips and spine",
                "Encourages a calm, slow breath",
            ),
            safetyTips = listOf(
                "Bend your knees generously if your hamstrings are tight or your back rounds strongly.",
                "Skip deep forward bends with a recent back or disc injury unless a professional has cleared it.",
                "Rise slowly to avoid light-headedness.",
            ),
        ),
        exercise(
            id = 404, categoryId = SURYA_NAMASKAR_CATEGORY_ID, order = 3,
            name = "Equestrian Pose (Ashwa Sanchalanasana)",
            image = "workout_surya_equestrian_pose",
            videoId = "Alx3Cdzpkns", // Yoga & You: "How to do Ashwa Sanchalanasana - The Equestrian Pose"
            difficulty = Difficulty.BEGINNER, durationSeconds = 30, repetitions = 2, caloriesPerMinute = 3.0,
            description = "Steps 4 and 9 of Surya Namaskar. A low lunge with the back knee down: step the right leg back in step 4 and bring it forward again in step 9. Breathe in.",
            instructions = listOf(
                "From Hand to Foot Pose, place your palms on the floor beside your feet.",
                "Breathing in, step your right leg far back and lower the right knee to the floor.",
                "Keep your left knee directly above your left ankle, with the foot between your hands.",
                "Lift your chest and look forward or slightly up.",
                "Hold for 3 to 5 breaths, then switch sides. Count 2 holds on each side.",
            ),
            benefits = listOf(
                "Stretches the hip flexors and front of the thigh",
                "Strengthens the legs",
                "Opens the chest",
            ),
            safetyTips = listOf(
                "Put a folded blanket under the back knee if it is uncomfortable.",
                "Keep the front knee over the ankle, not past the toes.",
                "Keep your fingertips on blocks if your hands do not reach the floor.",
            ),
        ),
        exercise(
            id = 405, categoryId = SURYA_NAMASKAR_CATEGORY_ID, order = 4,
            name = "Plank Pose (Dandasana)",
            image = "workout_surya_plank_pose",
            videoId = "RG4PwUP5njo", // Yoga Screen: "Plank Pose (Phalakasana) Tutorial"
            difficulty = Difficulty.INTERMEDIATE, durationSeconds = 30, repetitions = 3, caloriesPerMinute = 4.0,
            description = "Step 5 of Surya Namaskar, also called Stick Pose. Breathe in as you step back into a straight line from head to heels.",
            instructions = listOf(
                "From Equestrian Pose, breathing in, step your left leg back beside the right.",
                "Place your hands under your shoulders and spread your fingers.",
                "Make a straight line from head to heels: tighten your stomach and thigh muscles.",
                "Look at the floor just in front of your hands to keep your neck long.",
                "Hold for 3 to 5 breaths. Repeat 3 times.",
            ),
            benefits = listOf(
                "Strengthens the core, shoulders and arms",
                "Builds full-body stability",
                "Prepares the body for the next pose",
            ),
            safetyTips = listOf(
                "Lower your knees to the floor to make it easier.",
                "Don't let your hips sag or lift high.",
                "Spread the weight across your whole hand to protect your wrists.",
            ),
        ),
        exercise(
            id = 406, categoryId = SURYA_NAMASKAR_CATEGORY_ID, order = 5,
            name = "Eight-Limbed Salute (Ashtanga Namaskara)",
            image = "workout_surya_eight_limbed_salute",
            videoId = "9bzRijOML3A", // Shanti Moves: "How to do Eight Limb Pose | Ashtanga Namaskara"
            difficulty = Difficulty.INTERMEDIATE, durationSeconds = 15, repetitions = 3, caloriesPerMinute = 3.0,
            description = "Step 6 of Surya Namaskar. Breathe out as you lower your knees, chest and chin, so eight points touch the floor: feet, knees, hands, chest and chin.",
            instructions = listOf(
                "From Plank Pose, breathing out, lower your knees to the floor.",
                "Keep your hips slightly raised and slide your chest down between your hands.",
                "Rest your chin on the floor, elbows pointing back and close to your sides.",
                "Check that your toes, knees, hands, chest and chin all touch the floor.",
                "Hold for 1 or 2 breaths. Repeat 3 times.",
            ),
            benefits = listOf(
                "Strengthens the arms and upper back",
                "Builds control for lowering the body",
                "Prepares the spine for the backbend that follows",
            ),
            safetyTips = listOf(
                "Lower slowly. Don't drop onto your chest.",
                "Keep your elbows close to your body to protect your shoulders.",
                "Rest your forehead instead of your chin if your neck is uncomfortable.",
            ),
        ),
        exercise(
            id = 407, categoryId = SURYA_NAMASKAR_CATEGORY_ID, order = 6,
            name = "Cobra Pose (Bhujangasana)",
            image = "workout_surya_cobra_pose",
            videoId = "qp1jcVFbXuE", // Canadian Chiropractic Guideline Initiative: "Cobra - Bhujangasana"
            difficulty = Difficulty.BEGINNER, durationSeconds = 20, repetitions = 3, caloriesPerMinute = 2.5,
            description = "Step 7 of Surya Namaskar. Breathe in as you slide forward and lift your chest into a gentle backbend.",
            instructions = listOf(
                "From the Eight-Limbed Salute, lower your hips and lie on your front, tops of the feet on the floor.",
                "Keep your hands under your shoulders and your elbows close to your sides.",
                "Breathing in, press into your hands and lift your chest, using your back muscles more than your arms.",
                "Keep your elbows slightly bent, your shoulders away from your ears and your hips on the floor.",
                "Hold for 2 or 3 breaths, then breathe out and lower down. Repeat 3 times.",
            ),
            benefits = listOf(
                "Strengthens the muscles along the spine",
                "Stretches the chest, shoulders and abdomen",
                "Improves back mobility",
            ),
            safetyTips = listOf(
                "Lift only as high as is comfortable for your lower back.",
                "Keep your neck long. Don't throw your head back.",
                "Avoid this pose during pregnancy or after recent abdominal surgery.",
            ),
        ),
        exercise(
            id = 408, categoryId = SURYA_NAMASKAR_CATEGORY_ID, order = 7,
            name = "Downward Dog (Adho Mukha Svanasana)",
            image = "workout_surya_downward_dog",
            videoId = "j97SSGsnCAQ", // Yoga With Adriene: "Downward Dog - Downward Facing Dog Yoga Pose"
            difficulty = Difficulty.BEGINNER, durationSeconds = 30, repetitions = 3, caloriesPerMinute = 3.0,
            description = "Step 8 of Surya Namaskar, also called Mountain Pose (Parvatasana). Breathe out as you lift your hips into an upside-down V.",
            instructions = listOf(
                "From Cobra Pose, tuck your toes under.",
                "Breathing out, press into your hands and lift your hips up and back.",
                "Make an upside-down V: arms and back in one line, head between your upper arms.",
                "Press your heels toward the floor; they don't need to touch it.",
                "Hold for 3 to 5 breaths. Repeat 3 times.",
            ),
            benefits = listOf(
                "Stretches the hamstrings, calves and shoulders",
                "Strengthens the arms and upper back",
                "Lengthens the whole spine",
            ),
            safetyTips = listOf(
                "Bend your knees to keep your back long if your hamstrings are tight.",
                "Come out of the pose if you have high blood pressure or feel pressure in your head.",
                "Spread your fingers wide to take weight off your wrists.",
            ),
        ),
        exercise(
            id = 409, categoryId = SURYA_NAMASKAR_CATEGORY_ID, order = 8,
            name = "Complete Surya Namaskar Round",
            image = "workout_surya_full_round",
            videoId = "_2GgRQJ9IbU", // The Yoga Institute: "How To Perform Surya Namaskar for Beginners ... 12 Easy Steps"
            difficulty = Difficulty.INTERMEDIATE, durationSeconds = 300, repetitions = 6, caloriesPerMinute = 5.0,
            description = "All 12 steps in one flowing sequence, one breath per step. One round is the 12 steps leading with the right leg, then 12 steps leading with the left. Start with 6 rounds in about 5 minutes; with practice, build up to 12 rounds.",
            instructions = listOf(
                "Prayer Pose (Pranamasana): stand with palms together at your chest. Breathe out.",
                "Raised Arms Pose (Hasta Uttanasana): sweep your arms overhead and arch back slightly. Breathe in.",
                "Hand to Foot Pose (Hasta Padasana): fold forward and bring your hands beside your feet. Breathe out.",
                "Equestrian Pose (Ashwa Sanchalanasana): step your right leg back, knee down, chest lifted. Breathe in.",
                "Plank Pose (Dandasana): step your left leg back so your body is in a straight line. Breathe in.",
                "Eight-Limbed Salute (Ashtanga Namaskara): lower your knees, chest and chin to the floor. Breathe out.",
                "Cobra Pose (Bhujangasana): slide forward and lift your chest. Breathe in.",
                "Downward Dog (Parvatasana): lift your hips into an upside-down V. Breathe out.",
                "Equestrian Pose (Ashwa Sanchalanasana): step your right foot forward between your hands. Breathe in.",
                "Hand to Foot Pose (Hasta Padasana): bring your left foot forward and fold. Breathe out.",
                "Raised Arms Pose (Hasta Uttanasana): roll up and sweep your arms overhead. Breathe in.",
                "Prayer Pose (Pranamasana): lower your palms to your chest and relax. Breathe out.",
                "Repeat steps 1 to 12 leading with the left leg to finish one full round. Rest for a few breaths between rounds.",
            ),
            benefits = listOf(
                "Combines stretching and strengthening for the whole body in one sequence",
                "Gently raises the heart rate when practised at a steady pace",
                "Coordinates movement with breathing",
                "Makes a complete warm-up or a short stand-alone practice",
            ),
            safetyTips = listOf(
                "Practise each pose on its own before linking them into rounds.",
                "Move at the pace of your breath. Never rush or hold your breath.",
                "Practise on an empty stomach, or wait 2 to 3 hours after a meal.",
                "Get advice from a doctor first if you are pregnant or have high blood pressure, heart disease, a hernia, or a back or wrist injury.",
            ),
        ),
    )

    /** Attribution for a third-party photo. */
    private class Credit(val text: String, val sourceUrl: String, val licenseUrl: String?)

    private fun exercise(
        id: Long,
        categoryId: Long,
        order: Int,
        name: String,
        image: String,
        credit: Credit? = null,
        videoId: String,
        difficulty: Difficulty,
        durationSeconds: Int,
        repetitions: Int,
        caloriesPerMinute: Double,
        description: String,
        instructions: List<String>,
        benefits: List<String>,
        safetyTips: List<String>,
    ) = YogaExerciseEntity(
        id = id,
        categoryId = categoryId,
        name = name,
        description = description,
        imageUrl = BundledImage.uri(image),
        videoUrl = YouTube.watchUrl(videoId),
        difficulty = difficulty.name,
        durationSeconds = durationSeconds,
        recommendedRepetitions = repetitions,
        benefits = benefits.joinLines(),
        instructions = instructions.joinLines(),
        safetyTips = safetyTips.joinLines(),
        approxCaloriesPerMinute = caloriesPerMinute,
        sortOrder = order,
        imageCredit = credit?.text.orEmpty(),
        imageSourceUrl = credit?.sourceUrl.orEmpty(),
        imageLicenseUrl = credit?.licenseUrl.orEmpty(),
    )
}
