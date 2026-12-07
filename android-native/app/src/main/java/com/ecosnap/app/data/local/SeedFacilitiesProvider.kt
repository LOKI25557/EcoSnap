package com.ecosnap.app.data.local

import android.content.Context
import com.ecosnap.app.data.local.entity.FacilityEntity
import com.ecosnap.app.domain.model.Facility
import com.ecosnap.app.domain.model.FacilityType
import com.ecosnap.app.domain.model.RecyclingCenter
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONArray
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SeedFacilitiesProvider @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun loadRecyclingCenters(): List<RecyclingCenter> {
        return try {
            val json = context.assets.open("data/recycling_centers.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val coord = obj.getJSONObject("coordinate")
                    val matsArr = obj.optJSONArray("acceptedMaterials")
                    val mats = buildList {
                        if (matsArr != null) {
                            for (j in 0 until matsArr.length()) add(matsArr.getString(j))
                        }
                    }
                    add(
                        RecyclingCenter(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            latitude = coord.getDouble("latitude"),
                            longitude = coord.getDouble("longitude"),
                            address = obj.getString("address"),
                            acceptedMaterials = mats,
                            openingHours = obj.optString("openingHours", "Mon-Sat: 9AM-6PM"),
                            rating = obj.optDouble("rating", 4.6),
                            contactNumber = obj.optString("contactNumber", ""),
                            website = obj.optString("website", "")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            getBuiltinFacilities().map {
                RecyclingCenter(
                    id = it.id,
                    name = it.name,
                    latitude = it.latitude,
                    longitude = it.longitude,
                    address = it.address,
                    acceptedMaterials = it.acceptedMaterials,
                    openingHours = it.openingHours,
                    rating = it.rating,
                    contactNumber = it.phone,
                    website = it.website
                )
            }
        }
    }

    fun getBuiltinFacilityEntities(): List<FacilityEntity> = getBuiltinFacilities().map { f ->
        FacilityEntity(
            id = f.id,
            name = f.name,
            type = f.type.firestoreValue,
            description = f.description,
            latitude = f.latitude,
            longitude = f.longitude,
            address = f.address,
            phone = f.phone,
            website = f.website,
            openingHours = f.openingHours,
            acceptedMaterialsCsv = f.acceptedMaterials.joinToString(","),
            verified = f.verified,
            isActive = f.isActive,
            rating = f.rating,
            reviewCount = f.reviewCount
        )
    }

    fun getBuiltinFacilities(): List<Facility> = listOf(
        Facility(
            id = "in-13",
            name = "Brookfield E-Waste & Clean Tech Hub",
            type = FacilityType.EWASTE_FACILITY,
            description = "Certified e-waste, batteries, and metal drop-off center in Brookfield.",
            latitude = 12.9715,
            longitude = 77.7170,
            address = "ITPL Main Road, Brookfield, Bengaluru 560066",
            phone = "+91 80 4123 4567",
            website = "https://ecosnap.app/centers/brookfield",
            openingHours = "Mon-Sat: 9AM-7PM",
            acceptedMaterials = listOf("electronic", "e-waste", "battery", "metal", "plastic"),
            rating = 4.8,
            reviewCount = 42
        ),
        Facility(
            id = "in-12",
            name = "Clean India E-Waste Recycler Hub",
            type = FacilityType.EWASTE_FACILITY,
            description = "Electronics and rechargeable battery recovery depot on ORR.",
            latitude = 12.9553,
            longitude = 77.6984,
            address = "Outer Ring Road, Marathahalli, Bengaluru 560037",
            phone = "+91 80 9988 7766",
            website = "https://ecosnap.app/centers/marathahalli",
            openingHours = "Mon-Sat: 9AM-6PM",
            acceptedMaterials = listOf("electronic", "battery", "metal", "plastic", "paper"),
            rating = 4.7,
            reviewCount = 31
        ),
        Facility(
            id = "in-14",
            name = "Hoodi BBMP Dry Waste Collection Centre (DWCC)",
            type = FacilityType.RECYCLING_CENTER,
            description = "Municipal dry waste collection center accepting plastic, paper, glass, and metal.",
            latitude = 12.9910,
            longitude = 77.7120,
            address = "Hoodi Circle, Mahadevapura, Bengaluru 560048",
            phone = "+91 80 2266 1122",
            website = "https://bbmp.gov.in/solid-waste",
            openingHours = "Mon-Sat: 7AM-5PM",
            acceptedMaterials = listOf("plastic", "paper", "cardboard", "glass", "metal"),
            rating = 4.5,
            reviewCount = 19
        ),
        Facility(
            id = "in-11",
            name = "ITC WOW (Wellbeing Out of Waste) Depot",
            type = FacilityType.RECYCLING_CENTER,
            description = "Clean paper, cardboard, and dry plastic recovery center.",
            latitude = 12.9698,
            longitude = 77.7499,
            address = "Whitefield Main Road, Bengaluru 560066",
            phone = "+91 80 2500 1122",
            website = "https://itcportal.com/sustainability/wow",
            openingHours = "Mon-Sat: 8AM-5PM",
            acceptedMaterials = listOf("paper", "cardboard", "plastic", "metal"),
            rating = 4.9,
            reviewCount = 58
        ),
        Facility(
            id = "in-15",
            name = "Bellandur EcoDrop Electronics & Hazardous Hub",
            type = FacilityType.EWASTE_FACILITY,
            description = "Authorized electronics and hazardous battery drop-off point.",
            latitude = 12.9260,
            longitude = 77.6840,
            address = "Near RMZ Ecoworld, Bellandur, Bengaluru 560103",
            phone = "+91 98860 12345",
            website = "https://ecosnap.app/centers/bellandur",
            openingHours = "Mon-Sun: 9AM-8PM",
            acceptedMaterials = listOf("electronic", "battery", "metal"),
            rating = 4.6,
            reviewCount = 24
        ),
        Facility(
            id = "in-16",
            name = "Mahadevapura Community Donation & Reuse Depot",
            type = FacilityType.DONATION_CENTER,
            description = "Community reuse station for clothes, books, household goods, and clean containers.",
            latitude = 12.9860,
            longitude = 77.7010,
            address = "Main Road, Mahadevapura, Bengaluru 560048",
            phone = "+91 80 4455 6677",
            website = "https://ecosnap.app/centers/mahadevapura-donation",
            openingHours = "Mon-Sun: 9AM-6PM",
            acceptedMaterials = listOf("clothing", "furniture", "book", "plastic"),
            rating = 4.7,
            reviewCount = 15
        ),
        Facility(
            id = "in-5",
            name = "BBMP Dry Waste Collection Centre - Indiranagar",
            type = FacilityType.RECYCLING_CENTER,
            description = "Sorted dry recyclables drop-off center.",
            latitude = 12.9784,
            longitude = 77.6408,
            address = "100ft Road, Indiranagar, Bengaluru 560038",
            phone = "+91 80 2266 0000",
            website = "https://bbmp.gov.in/solid-waste",
            openingHours = "Mon-Sat: 7AM-5PM",
            acceptedMaterials = listOf("plastic", "paper", "cardboard", "metal", "glass"),
            rating = 4.6,
            reviewCount = 27
        ),
        Facility(
            id = "in-6",
            name = "Hasiru Dala E-Waste & Electronics Recycler",
            type = FacilityType.EWASTE_FACILITY,
            description = "Inclusive waste picker collective & certified e-waste hub.",
            latitude = 12.9345,
            longitude = 77.6256,
            address = "80 Feet Rd, Koramangala 4th Block, Bengaluru 560034",
            phone = "+91 97421 12345",
            website = "https://hasirudala.in",
            openingHours = "Mon-Sat: 9AM-6PM",
            acceptedMaterials = listOf("electronic", "battery", "metal"),
            rating = 4.8,
            reviewCount = 63
        ),
        Facility(
            id = "in-8",
            name = "Daily Dump Organic Waste & Composting Depot",
            type = FacilityType.RECYCLING_CENTER,
            description = "Organic waste composting and terracotta khamba center.",
            latitude = 12.9298,
            longitude = 77.5824,
            address = "14th Main, 4th Block, Jayanagar, Bengaluru 560011",
            phone = "+91 80 4115 8380",
            website = "https://dailydump.org",
            openingHours = "Tue-Sun: 7AM-3PM",
            acceptedMaterials = listOf("organic", "compost", "food", "wood"),
            rating = 4.7,
            reviewCount = 49
        ),
        Facility(
            id = "in-9",
            name = "EcoWise SafeDrop Battery & Hazardous Hub",
            type = FacilityType.EWASTE_FACILITY,
            description = "Safe disposal for lithium batteries and small electronics.",
            latitude = 12.9116,
            longitude = 77.6474,
            address = "27th Main, Sector 1, HSR Layout, Bengaluru 560102",
            phone = "+91 98860 55443",
            website = "https://ecowise.org.in",
            openingHours = "Mon-Sun: 9AM-7PM",
            acceptedMaterials = listOf("battery", "electronic"),
            rating = 4.5,
            reviewCount = 18
        ),
        Facility(
            id = "in-1",
            name = "EcoSnap Material Recovery & Recycling Hub",
            type = FacilityType.RECYCLING_CENTER,
            description = "Central Bengaluru multi-stream material recovery hub.",
            latitude = 12.9716,
            longitude = 77.5946,
            address = "MG Road Clean Energy Station, Bengaluru 560001",
            phone = "+91 80 2558 0001",
            website = "https://ecosnap.app/centers/bengaluru-1",
            openingHours = "Mon-Sat: 8AM-6PM",
            acceptedMaterials = listOf("plastic", "glass", "paper", "cardboard", "metal"),
            rating = 4.8,
            reviewCount = 74
        ),
        Facility(
            id = "in-10",
            name = "Goonj Dropping Center - Clothes & Dry Goods",
            type = FacilityType.DONATION_CENTER,
            description = "Civic reuse center for textiles, books, and household items.",
            latitude = 12.9986,
            longitude = 77.5704,
            address = "8th Cross, Sampige Road, Malleshwaram, Bengaluru 560003",
            phone = "+91 80 2345 6789",
            website = "https://goonj.org",
            openingHours = "Mon-Sun: 9:30AM-5:30PM",
            acceptedMaterials = listOf("clothing", "furniture", "book", "paper"),
            rating = 4.9,
            reviewCount = 91
        )
    )
}
