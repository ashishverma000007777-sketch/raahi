package `in`.raahi.app.ui.screens.jobs

data class ProblemType(
    val id: String,
    val label: String,
    val subtitle: String,
    val emoji: String,
    val suggestedReward: Int,
    val estimatedRange: String,
)

val PROBLEM_TYPES = listOf(
    ProblemType(
        id = "breakdown",
        label = "Breakdown",
        subtitle = "Won’t start, overheating, warning light",
        emoji = "🚗",
        suggestedReward = 350,
        estimatedRange = "₹300 – ₹500",
    ),
    ProblemType(
        id = "puncture",
        label = "Tyre",
        subtitle = "Puncture, flat, burst or wheel change",
        emoji = "🛞",
        suggestedReward = 325,
        estimatedRange = "₹250 – ₹400",
    ),
    ProblemType(
        id = "battery",
        label = "Battery",
        subtitle = "Jump-start or battery replacement",
        emoji = "🔋",
        suggestedReward = 300,
        estimatedRange = "₹250 – ₹400",
    ),
    ProblemType(
        id = "fuel",
        label = "Fuel",
        subtitle = "Ran out of petrol, diesel or CNG",
        emoji = "⛽",
        suggestedReward = 200,
        estimatedRange = "₹150 – ₹300 + fuel",
    ),
    ProblemType(
        id = "towing",
        label = "Towing",
        subtitle = "Flatbed or wheel-lift to a garage",
        emoji = "🚛",
        suggestedReward = 1200,
        estimatedRange = "₹900 – ₹1,500",
    ),
    ProblemType(
        id = "other",
        label = "Other mechanical",
        subtitle = "Clutch, brakes, lockout and more",
        emoji = "⚙️",
        suggestedReward = 350,
        estimatedRange = "₹250 – ₹500",
    ),
)

val QUICK_PRICES = listOf(150, 250, 350, 500, 800, 1200)
