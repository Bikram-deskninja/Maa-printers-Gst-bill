package com.example.data

data class IndianState(val name: String, val code: String)

object BillingConstants {
    val COPY_TYPES = listOf(
        "(ORIGINAL FOR RECIPIENT)",
        "(DUPLICATE FOR TRANSPORTER)",
        "(TRIPLICATE FOR SUPPLIER)"
    )

    val GST_RATES = listOf(0.0, 5.0, 12.0, 18.0, 28.0)

    val COMMON_UNITS = listOf(
        "pcs", "nos", "set", "book", "copy", "pkt", "box", "rim", "sq.ft", "job", "lot", "mtr", "kg"
    )

    val INDIAN_STATES = listOf(
        IndianState("Jammu & Kashmir", "01"),
        IndianState("Himachal Pradesh", "02"),
        IndianState("Punjab", "03"),
        IndianState("Chandigarh", "04"),
        IndianState("Uttarakhand", "05"),
        IndianState("Haryana", "06"),
        IndianState("Delhi", "07"),
        IndianState("Rajasthan", "08"),
        IndianState("Uttar Pradesh", "09"),
        IndianState("Bihar", "10"),
        IndianState("Sikkim", "11"),
        IndianState("Arunachal Pradesh", "12"),
        IndianState("Nagaland", "13"),
        IndianState("Manipur", "14"),
        IndianState("Mizoram", "15"),
        IndianState("Tripura", "16"),
        IndianState("Meghalaya", "17"),
        IndianState("Assam", "18"),
        IndianState("West Bengal", "19"),
        IndianState("Jharkhand", "20"),
        IndianState("Odisha", "21"),
        IndianState("Chhattisgarh", "22"),
        IndianState("Madhya Pradesh", "23"),
        IndianState("Gujarat", "24"),
        IndianState("Dadra & Nagar Haveli and Daman & Diu", "26"),
        IndianState("Maharashtra", "27"),
        IndianState("Andhra Pradesh", "37"),
        IndianState("Karnataka", "29"),
        IndianState("Goa", "30"),
        IndianState("Lakshadweep", "31"),
        IndianState("Kerala", "32"),
        IndianState("Tamil Nadu", "33"),
        IndianState("Puducherry", "34"),
        IndianState("Andaman & Nicobar Islands", "35"),
        IndianState("Telangana", "36"),
        IndianState("Ladakh", "38")
    ).sortedBy { it.name }

    fun stateNameForCode(code: String): String {
        val normalized = code.trim().padStart(2, '0')
        return INDIAN_STATES.firstOrNull { it.code == normalized }?.name ?: ""
    }

    fun stateCodeForName(name: String): String {
        return INDIAN_STATES.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }?.code ?: ""
    }
}
