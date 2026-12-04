package com.example.domain

import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

enum class MealSlot(val label: String) {
    BREAKFAST("Breakfast"),
    MORNING_SNACK("Morning Snack"),
    LUNCH("Lunch"),
    EVENING_SNACK("Evening Snack"),
    DINNER("Dinner")
}

data class DietMeal(
    val id: String,
    val slot: MealSlot,
    val name: String,
    val isVeg: Boolean,
    val tags: List<String>, // e.g., "dairy", "nuts", "eggs", "gluten", "soy"
    val ingredients: List<String>,
    val prepInstructions: String,
    val nutritionSummary: String,
    val accentTag: String
)

object DietCatalog {
    val allMeals: List<DietMeal> = listOf(
        // BREAKFAST
        DietMeal(
            "bf_chilla", MealSlot.BREAKFAST, "Moong Dal Chilla & Mint Chutney", true, emptyList(),
            listOf("1 cup soaked yellow moong dal", "1/4 cup chopped onion & tomato", "1 tsp ginger-green chili paste", "Fresh coriander & mint"),
            "Blend soaked moong dal into a smooth batter, fold in veggies and spices, and pan-cook crisp on a lightly oiled tawa.",
            "Rich plant protein (~18g), slow-digesting carbs & iron for morning energy.", "Indian Classic"
        ),
        DietMeal(
            "bf_poha", MealSlot.BREAKFAST, "Kanda Batata Poha with Peanuts", true, listOf("nuts"),
            listOf("1.5 cups flattened rice (poha)", "2 tbsp roasted peanuts", "1 small onion, curry leaves, mustard seeds", "Turmeric & fresh lemon juice"),
            "Rinse poha gently. Temper mustard seeds, curry leaves, onions, and turmeric in 1 tsp oil; toss poha and top with roasted peanuts and lemon.",
            "Light glycogen fuel (~42g carbs, ~9g protein) + B vitamins.", "Quick Energy"
        ),
        DietMeal(
            "bf_oats", MealSlot.BREAKFAST, "Warm Masala Oats Upma", true, listOf("gluten"),
            listOf("1 cup rolled oats", "1/2 cup mixed carrots, peas & beans", "1/2 tsp cumin & mustard seeds", "1 tbsp roasted cashews or seeds"),
            "Dry-roast oats for 2 mins. Saute spices and veggies, add 1.5 cups water and simmer oats until fluffy.",
            "High soluble fiber (~11g protein, beta-glucan) for sustained fullness.", "Balanced Fiber"
        ),
        DietMeal(
            "bf_egg_bhurji", MealSlot.BREAKFAST, "Spiced Egg Bhurji & 2 Multigrain Rotis", false, listOf("eggs", "gluten"),
            listOf("3 whole eggs", "1 chopped onion, 1 tomato, coriander", "1/2 tsp turmeric & cumin", "2 whole-wheat/multigrain rotis"),
            "Saute onions and tomatoes with spices, scramble whisked eggs softly on low flame, garnish with coriander, and serve with warm rotis.",
            "Complete amino acid recovery (~22g protein, choline & healthy fats).", "High Protein"
        ),
        DietMeal(
            "bf_idli", MealSlot.BREAKFAST, "Steamed Idli with Vegetable Sambar", true, emptyList(),
            listOf("3 fermented rice-urad idlis", "1 bowl lentil sambar with drumstick/carrot", "1 tbsp coconut-roasted chana chutney"),
            "Steam fermented batter idlis for 10 mins and serve hot with aromatic toor dal vegetable sambar.",
            "Gut-friendly fermented carbs + lentil protein (~15g protein).", "Gut Friendly"
        ),

        // MORNING SNACK
        DietMeal(
            "ms_sprouts", MealSlot.MORNING_SNACK, "Moong & Kala Chana Sprouts Chaat", true, emptyList(),
            listOf("1 cup steamed sprouted moong & kala chana", "Diced cucumber, tomato & pomegranate", "Roasted cumin powder, chaat masala & lemon"),
            "Lightly steam sprouts for easy digestion, toss with crunchy vegetables, spices, and fresh lemon juice.",
            "Bioavailable plant protein (~14g), enzymes & vitamin C.", "Fresh Crunch"
        ),
        DietMeal(
            "ms_banana_sattu", MealSlot.MORNING_SNACK, "Sattu Banana Recovery Drink", true, emptyList(),
            listOf("3 tbsp roasted Bengal gram flour (sattu)", "1 ripe banana", "250ml chilled water or almond milk", "Pinch of cinnamon or cardamom"),
            "Whisk sattu smoothly into water/milk and pair alongside sliced banana (or blend together for 15 seconds).",
            "Traditional Indian natural protein (~14g), potassium & electrolytes.", "Desi Power"
        ),
        DietMeal(
            "ms_curd_fruit", MealSlot.MORNING_SNACK, "Homemade Dahi & Seasonal Fruit Bowl", true, listOf("dairy"),
            listOf("1 bowl fresh thick curd (dahi)", "1/2 cup papaya, guava or apple chunks", "1 tbsp pumpkin & flax seeds"),
            "Whisk chilled curd smoothly, top with diced seasonal fruit and toasted seeds.",
            "Probiotics, calcium & antioxidants (~10g protein).", "Probiotic Boost"
        ),
        DietMeal(
            "ms_boiled_eggs", MealSlot.MORNING_SNACK, "2 Boiled Eggs with Black Pepper & Apple", false, listOf("eggs"),
            listOf("2 hard-boiled eggs", "Freshly cracked black pepper & rock salt", "1 medium crisp apple"),
            "Slice boiled eggs, season lightly with pepper and rock salt, and enjoy alongside fresh apple slices.",
            "Clean portable protein (~13g) + pectin fiber.", "Clean Fuel"
        ),

        // LUNCH
        DietMeal(
            "ln_dal_thali", MealSlot.LUNCH, "Balanced Indian Dal, Sabzi, Rice & Curd Thali", true, listOf("dairy"),
            listOf("1 bowl yellow toor/masoor dal tadka", "1 bowl seasonal stir-fried bhindi or palak", "1 cup steamed rice + 1 roti", "1 small bowl cucumber raita"),
            "Simmer dal with garlic-cumin tadka, serve alongside sautéed greens, steamed rice, whole-wheat roti, and cooling raita.",
            "Complete amino profile from dal + grain (~24g protein, complex carbs & micronutrients).", "Wholesome Thali"
        ),
        DietMeal(
            "ln_rajma", MealSlot.LUNCH, "Rajma Chawal with Kachumber Salad", true, emptyList(),
            listOf("1 bowl slow-cooked red kidney bean curry", "1 cup jeera basmati rice", "Fresh onion-tomato-cucumber kachumber salad"),
            "Simmer soaked rajma in ginger-garlic tomato gravy until creamy; serve with fragrant cumin rice and crisp salad.",
            "High iron, potassium & plant protein (~22g) for afternoon strength.", "Comfort Classic"
        ),
        DietMeal(
            "ln_paneer_roti", MealSlot.LUNCH, "Palak Paneer with 2 Jowar/Wheat Rotis", true, listOf("dairy"),
            listOf("120g fresh paneer cubes", "2 cups blanched spinach puree", "Garlic, ginger, cumin & 2 rotis"),
            "Simmer blanched spinach puree with light garlic-tomato masala, fold in soft paneer cubes, and serve with warm rotis.",
            "Calcium, iron & slow-release casein protein (~26g protein).", "Strength Meal"
        ),
        DietMeal(
            "ln_chicken_rice", MealSlot.LUNCH, "Home-Style Chicken Curry, Brown/White Rice & Salad", false, emptyList(),
            listOf("150g skinless chicken breast/thigh", "Onion-tomato-ginger-garlic masala", "1 cup steamed rice + green salad"),
            "Simmer marinated chicken in aromatic whole-spice tomato-onion gravy for 20 mins; pair with rice and fresh salad.",
            "High lean protein (~35g) for muscle repair and training recovery.", "Lean Recovery"
        ),
        DietMeal(
            "ln_fish_thali", MealSlot.LUNCH, "Mustard/Turmeric Fish Curry with Steamed Rice", false, emptyList(),
            listOf("150g rohu or mackerel fillet", "Turmeric, mustard/tomato light gravy", "1 cup steamed rice + sautéed greens"),
            "Lightly pan-sear turmeric-rubbed fish and simmer briefly in thin mustard or tomato-coriander gravy; serve with rice.",
            "Omega-3 fatty acids + ~32g high-quality protein for joint health.", "Joint Recovery"
        ),

        // EVENING SNACK
        DietMeal(
            "es_chana", MealSlot.EVENING_SNACK, "Roasted Kala Chana & Nimbu Pani", true, emptyList(),
            listOf("1 handful (40g) dry-roasted chana", "1 glass lemon water with pinch of black salt", "Optional 5 soaked almonds"),
            "Pair crunchy dry-roasted chickpeas with hydrating homemade electrolyte nimbu pani before evening training.",
            "Pre-workout steady carbs, ~9g protein & sodium-potassium balance.", "Pre-Workout"
        ),
        DietMeal(
            "es_makhana", MealSlot.EVENING_SNACK, "Ghee-Roasted Makhana & Green Tea", true, listOf("dairy"),
            listOf("1.5 cups lotus seeds (makhana)", "1/2 tsp cow ghee & rock salt/pepper", "1 cup warm tulsi or green tea"),
            "Slow-roast makhana in a dry pan with 1/2 tsp ghee until crisp and lightly salted; enjoy with soothing herbal tea.",
            "Light mineral-rich snack supporting bone and tendon recovery.", "Light & Crisp"
        ),
        DietMeal(
            "es_peanut_banana", MealSlot.EVENING_SNACK, "Whole-Wheat Toast with Peanut Butter & Banana", true, listOf("nuts", "gluten"),
            listOf("2 slices whole-wheat bread", "1.5 tbsp natural unsweetened peanut butter", "1 sliced banana + chia seeds"),
            "Toast bread lightly, spread natural peanut butter, and top with sliced banana and a sprinkle of chia seeds.",
            "Quick pre-calisthenics energy + ~13g protein.", "Energy Boost"
        ),
        DietMeal(
            "es_chicken_tikka", MealSlot.EVENING_SNACK, "Pan-Grilled Tandoori Chicken Strips", false, listOf("dairy"),
            listOf("100g chicken strips marinated in curd & tandoori spices", "Sliced cucumber & mint dip"),
            "Grill spiced yogurt-marinated chicken strips on a non-stick skillet for 6-8 mins until tender.",
            "Pure post-workout lean protein (~24g) with refreshing mint dip.", "Savory Protein"
        ),

        // DINNER
        DietMeal(
            "dn_khichdi", MealSlot.DINNER, "Moong Dal Vegetable Khichdi & Kadhi/Curd", true, listOf("dairy"),
            listOf("1/2 cup rice + 1/2 cup yellow moong dal", "Carrots, peas, bottle gourd & cumin", "1 tsp ghee + bowl of light curd"),
            "Pressure cook dal, rice, and chopped vegetables with turmeric and cumin for 3 whistles; finish with 1 tsp ghee.",
            "Easy-to-digest complete amino acids promoting deep restorative sleep.", "Sleep Friendly"
        ),
        DietMeal(
            "dn_soya_paneer", MealSlot.DINNER, "Tofu / Paneer & Bell Pepper Bhurji with Roti", true, listOf("soy", "dairy", "gluten"),
            listOf("120g crumbled tofu or paneer", "Bell peppers, onions, peas & turmeric", "2 light phulkas"),
            "Stir-fry colorful peppers and onions with mild spices, fold in crumbled tofu/paneer for 4 mins, and serve with phulkas.",
            "High protein (~25g) with colorful phytonutrients for overnight repair.", "Recovery Plate"
        ),
        DietMeal(
            "dn_chole_salad", MealSlot.DINNER, "Light Chickpea Stir-Fry & Millet Bhakri/Roti", true, emptyList(),
            listOf("1 cup boiled chickpeas", "Spinach, garlic, cumin & lemon", "1 jowar/bajra roti"),
            "Toss boiled chickpeas with sautéed garlic spinach and cumin; pair with a warm millet roti.",
            "Magnesium, zinc & slow fiber (~18g protein) for restful sleep.", "Mineral Rich"
        ),
        DietMeal(
            "dn_egg_curry", MealSlot.DINNER, "Home-Style Boiled Egg Curry & 2 Phulkas", false, listOf("eggs", "gluten"),
            listOf("2-3 boiled eggs", "Light onion-tomato-ginger gravy", "2 soft whole-wheat phulkas + cucumber"),
            "Simmer halved boiled eggs in a light spiced tomato-onion gravy and serve with soft phulkas.",
            "Balanced ~21g protein & micronutrients without heavy grease.", "Balanced Night"
        ),
        DietMeal(
            "dn_chicken_soup", MealSlot.DINNER, "Clear Herb Chicken & Vegetable Broth with Rice", false, emptyList(),
            listOf("140g shredded chicken breast", "Carrots, beans, ginger, garlic & black pepper", "1/2 cup steamed rice"),
            "Simmer chicken and diced veggies with ginger, garlic, and pepper for 20 mins; serve warm with steamed rice.",
            "Hydrating collagen-rich broth + ~30g easily digested protein.", "Light Recovery"
        )
    )

    fun shuffleDailyChart(
        isVegOnly: Boolean,
        allergiesRaw: String,
        seed: Long = System.currentTimeMillis()
    ): List<DietMeal> {
        val allergyTokens = allergiesRaw.lowercase()
            .split(",", " ", ";")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val rng = Random(seed)
        return MealSlot.entries.map { slot ->
            val candidates = filterMeals(slot, isVegOnly, allergyTokens)
            if (candidates.isNotEmpty()) {
                candidates[rng.nextInt(candidates.size)]
            } else {
                // Safe fallback without allergies if strict filter emptied slot
                allMeals.first { it.slot == slot }
            }
        }
    }

    fun replaceSingleMeal(
        currentMeal: DietMeal,
        isVegOnly: Boolean,
        allergiesRaw: String
    ): DietMeal {
        val allergyTokens = allergiesRaw.lowercase()
            .split(",", " ", ";")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val candidates = filterMeals(currentMeal.slot, isVegOnly, allergyTokens)
            .filter { it.id != currentMeal.id }
        return candidates.randomOrNull() ?: currentMeal
    }

    private fun filterMeals(
        slot: MealSlot,
        isVegOnly: Boolean,
        allergyTokens: List<String>
    ): List<DietMeal> {
        return allMeals.filter { meal ->
            val slotMatch = meal.slot == slot
            val vegMatch = !isVegOnly || meal.isVeg
            val allergySafe = allergyTokens.none { token ->
                meal.tags.any { tag -> tag.contains(token) || token.contains(tag) } ||
                    meal.ingredients.any { ing -> ing.lowercase().contains(token) } ||
                    meal.name.lowercase().contains(token)
            }
            slotMatch && vegMatch && allergySafe
        }
    }

    fun serializeMeals(meals: List<DietMeal>): String {
        val arr = JSONArray()
        meals.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("slot", m.slot.name)
                    put("name", m.name)
                    put("isVeg", m.isVeg)
                    put("tags", JSONArray(m.tags))
                    put("ingredients", JSONArray(m.ingredients))
                    put("prepInstructions", m.prepInstructions)
                    put("nutritionSummary", m.nutritionSummary)
                    put("accentTag", m.accentTag)
                }
            )
        }
        return arr.toString()
    }

    fun parseMeals(json: String): List<DietMeal> {
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val slotName = o.optString("slot", MealSlot.BREAKFAST.name)
                val slot = MealSlot.entries.firstOrNull { it.name == slotName } ?: MealSlot.BREAKFAST
                val tagsArr = o.optJSONArray("tags") ?: JSONArray()
                val ingArr = o.optJSONArray("ingredients") ?: JSONArray()
                DietMeal(
                    id = o.optString("id", "meal_$i"),
                    slot = slot,
                    name = o.optString("name", "Balanced Meal"),
                    isVeg = o.optBoolean("isVeg", true),
                    tags = (0 until tagsArr.length()).map { tagsArr.getString(it) },
                    ingredients = (0 until ingArr.length()).map { ingArr.getString(it) },
                    prepInstructions = o.optString("prepInstructions", ""),
                    nutritionSummary = o.optString("nutritionSummary", ""),
                    accentTag = o.optString("accentTag", "Balanced")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
