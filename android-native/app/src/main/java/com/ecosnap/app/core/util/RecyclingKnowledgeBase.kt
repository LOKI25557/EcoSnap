package com.ecosnap.app.core.util

import com.ecosnap.app.domain.model.WasteCategory

data class WasteKnowledge(
    val category: WasteCategory,
    val displayName: String,
    val binRecommendation: String,
    val description: String,
    val disposalMethod: String,
    val recyclingInstructions: List<String>,
    val precautions: List<String>,
    val ecoTips: List<String>,
    val decompositionTime: String,
    val commonExamples: List<String>,
    val recyclable: Boolean,
    val landfillImpact: String,
    val typicalRecyclingRate: Int?
)

object RecyclingKnowledgeBase {
    private val knowledgeMap: Map<WasteCategory, WasteKnowledge> = mapOf(
        WasteCategory.PLASTIC to WasteKnowledge(
            category = WasteCategory.PLASTIC,
            displayName = "Plastic",
            binRecommendation = "Blue Bin",
            description = "Plastic materials including bottles, bags, containers, packaging, and synthetic polymers (PET 1, HDPE 2, PP 5).",
            disposalMethod = "Sort by plastic type if required. Place clean, rinsed plastics in the blue recycling bin. Avoid loose plastic films/bags unless accepted.",
            recyclingInstructions = listOf(
                "Rinse containers to remove food residue",
                "Remove lids and caps if easy to separate",
                "Flatten bottles to save space in the bin",
                "Check the recycling symbol (1-7) for local acceptance",
                "Place in the blue recycling bin on collection day"
            ),
            precautions = listOf(
                "Do not include plastics contaminated with hazardous materials",
                "Avoid mixing plastic bags with rigid recyclables",
                "Never include medical or biohazard plastic waste"
            ),
            ecoTips = listOf(
                "Use reusable shopping bags, water bottles, and containers",
                "Choose products with minimal or plastic-free packaging",
                "Buy in bulk to reduce single-use packaging waste"
            ),
            decompositionTime = "450-1000 years",
            commonExamples = listOf("Plastic bottles", "Food containers", "Takeout boxes", "Packaging film"),
            recyclable = true,
            landfillImpact = "Plastic takes 450-1000 years to decompose, can leach toxins into groundwater, and fragments into microplastics.",
            typicalRecyclingRate = 32
        ),
        WasteCategory.PAPER to WasteKnowledge(
            category = WasteCategory.PAPER,
            displayName = "Paper & Cardboard",
            binRecommendation = "Blue Bin",
            description = "Paper and cardboard including newspapers, magazines, office paper, cardboard boxes, and paper bags.",
            disposalMethod = "Flatten cardboard boxes and keep dry. Place paper and cardboard in the blue dry recycling bin separate from wet waste.",
            recyclingInstructions = listOf(
                "Flatten cardboard boxes completely",
                "Remove plastic windows from envelopes or packaging tape",
                "Ensure paper is dry (wet/greasy paper cannot be recycled)",
                "Place in the blue recycling bin on collection day"
            ),
            precautions = listOf(
                "Do not include wet, greasy, or waxed paper (e.g. soiled pizza boxes)",
                "Paper towels, tissues, and napkins go in general/organic waste",
                "Avoid laminated or plastic-coated paper"
            ),
            ecoTips = listOf(
                "Opt for digital documents and e-receipts",
                "Reuse blank reverse sides of printed sheets",
                "Compost unbleached soiled paper without ink coatings"
            ),
            decompositionTime = "2-6 weeks (optimal), years (landfill)",
            commonExamples = listOf("Newspapers", "Cardboard boxes", "Office paper", "Cereal boxes"),
            recyclable = true,
            landfillImpact = "Recycling paper saves mature trees, cuts manufacturing water usage, and avoids methane from anaerobic landfills.",
            typicalRecyclingRate = 68
        ),
        WasteCategory.GLASS to WasteKnowledge(
            category = WasteCategory.GLASS,
            displayName = "Glass",
            binRecommendation = "Green Bin",
            description = "Glass bottles, jars, and food/beverage containers in clear, brown, or green glass.",
            disposalMethod = "Rinse thoroughly and place in the glass recycling bin. Wrap broken glass securely in newspaper to protect handlers.",
            recyclingInstructions = listOf(
                "Rinse bottles and jars to remove liquid and food residue",
                "Remove metal lids and caps",
                "Wrap broken glass in newspaper before disposal",
                "Place in the designated glass recycling bin"
            ),
            precautions = listOf(
                "Do not include ceramics, pottery, mirrors, light bulbs, or tempered glass",
                "Do not mix with general trash when intact"
            ),
            ecoTips = listOf(
                "Reuse glass jars for pantry storage",
                "Choose glass over single-use plastic since glass is infinitely recyclable"
            ),
            decompositionTime = "1 million years",
            commonExamples = listOf("Beverage bottles", "Food jars", "Sauce bottles"),
            recyclable = true,
            landfillImpact = "Glass never biodegrades in nature; recycling saves raw sand mining and furnace energy.",
            typicalRecyclingRate = 31
        ),
        WasteCategory.METAL to WasteKnowledge(
            category = WasteCategory.METAL,
            displayName = "Metal",
            binRecommendation = "Blue Bin",
            description = "Aluminum beverage cans, steel food tins, clean aluminum foil, and scrap metal items.",
            disposalMethod = "Rinse clean and place in the metal/dry recycling bin. Crush aluminum cans to save space.",
            recyclingInstructions = listOf(
                "Rinse cans and tins to remove food or drink residue",
                "Crush aluminum cans to reduce volume",
                "Keep sharp tin edges folded inward safely",
                "Place in the dry recycling bin"
            ),
            precautions = listOf(
                "Avoid aerosol cans unless completely depressurized and empty",
                "Never place metal cans containing paint or chemical solvents in standard bins"
            ),
            ecoTips = listOf(
                "Recycling aluminum saves ~95% of the energy required to smelt virgin ore",
                "Use refillable metal bottles and lunch containers"
            ),
            decompositionTime = "80-200 years",
            commonExamples = listOf("Aluminum soda cans", "Steel food cans", "Clean foil"),
            recyclable = true,
            landfillImpact = "Mining virgin aluminum ore is energy-intensive and generates toxic red mud tailings.",
            typicalRecyclingRate = 50
        ),
        WasteCategory.ORGANIC to WasteKnowledge(
            category = WasteCategory.ORGANIC,
            displayName = "Organic & Food Waste",
            binRecommendation = "Brown / Compost Bin",
            description = "Fruit/vegetable scraps, coffee grounds, eggshells, leaves, and biodegradable yard trimmings.",
            disposalMethod = "Place in the brown/wet compost bin or a home compost tumbler.",
            recyclingInstructions = listOf(
                "Separate fruit and vegetable scraps, coffee grounds, and eggshells",
                "Remove all produce stickers and plastic ties",
                "Layer greens with dry brown leaves (~2:1 ratio) when home composting",
                "Use finished nutrient-rich compost for plants and gardens"
            ),
            precautions = listOf(
                "Exclude plastic packaging, foil, and glass from wet waste",
                "Avoid meat, bones, dairy, and heavy oils in municipal/community bins unless permitted"
            ),
            ecoTips = listOf(
                "Start a small balcony or backyard compost bin",
                "Plan weekly meals to minimize household food waste"
            ),
            decompositionTime = "1-12 months (compost)",
            commonExamples = listOf("Fruit peels", "Vegetable scraps", "Coffee grounds", "Garden leaves"),
            recyclable = true,
            landfillImpact = "Organic waste buried in landfills produces methane, a greenhouse gas 21-28x more potent than CO2.",
            typicalRecyclingRate = 35
        ),
        WasteCategory.E_WASTE to WasteKnowledge(
            category = WasteCategory.E_WASTE,
            displayName = "E-Waste & Electronics",
            binRecommendation = "E-Waste Collection Center",
            description = "Smartphones, laptops, batteries, chargers, circuit boards, cables, and small electronic devices.",
            disposalMethod = "Drop off at a certified E-Waste collection hub or battery take-back kiosk. Never throw electronics or batteries in curbside bins.",
            recyclingInstructions = listOf(
                "Back up and wipe personal data from phones or laptops",
                "Keep lithium-ion batteries separated and tape terminals if exposed",
                "Locate the nearest certified E-Waste facility on the Centers tab",
                "Schedule a pickup or hand over in person"
            ),
            precautions = listOf(
                "Never dispose of batteries or electronics in household trash (fire & toxic risk)",
                "Do not puncture swollen lithium batteries",
                "Keep away from moisture and heat"
            ),
            ecoTips = listOf(
                "Repair or donate working electronics before recycling",
                "Use rechargeable batteries whenever possible",
                "Certified e-waste recovery reclaims up to 98% of copper, gold, and cobalt"
            ),
            decompositionTime = "Does not biodegrade safely",
            commonExamples = listOf("Batteries", "Chargers", "Phones", "Laptops", "Cables"),
            recyclable = true,
            landfillImpact = "E-waste leaks lead, mercury, cadmium, and lithium into soil and groundwater if landfilled.",
            typicalRecyclingRate = 20
        ),
        WasteCategory.UNKNOWN to WasteKnowledge(
            category = WasteCategory.UNKNOWN,
            displayName = "Unknown",
            binRecommendation = "General Waste / Verify Locally",
            description = "Items that could not be classified with sufficient confidence (below 30% threshold) or composite materials.",
            disposalMethod = "Check packaging resin/material codes or consult local municipal waste guidelines before discarding.",
            recyclingInstructions = listOf(
                "Take another clear, well-lit photo closer to the object",
                "Inspect the item for recycling symbols or material labels",
                "When uncertain, keep out of clean recycling bins to avoid contamination"
            ),
            precautions = listOf(
                "Do not contaminate blue dry-waste streams with unverified multi-layer composites",
                "Verify whether batteries or electronic components are embedded inside"
            ),
            ecoTips = listOf(
                "Favor mono-material packaging that is easy to identify and recycle"
            ),
            decompositionTime = "Varies by material",
            commonExamples = listOf("Multi-layer composites", "Mixed plastics"),
            recyclable = false,
            landfillImpact = "Contaminated recycling batches often get rejected and sent entirely to landfill.",
            typicalRecyclingRate = null
        )
    )

    fun getKnowledge(category: WasteCategory): WasteKnowledge =
        knowledgeMap[category] ?: knowledgeMap.getValue(WasteCategory.UNKNOWN)

    fun getAllKnowledge(): List<WasteKnowledge> = knowledgeMap.values.toList()
}
