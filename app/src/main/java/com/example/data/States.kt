package com.example.data

data class State(val code: String, val name: String)

object States {
    val list = listOf(
        State("27", "Maharashtra"),
        State("07", "Delhi"),
        State("24", "Gujarat"),
        State("29", "Karnataka"),
        State("09", "Uttar Pradesh"),
        State("33", "Tamil Nadu"),
        State("19", "West Bengal"),
        State("36", "Telangana"),
        State("37", "Andhra Pradesh"),
        State("23", "Madhya Pradesh"),
        State("30", "Goa"),
        State("03", "Punjab"),
        State("08", "Rajasthan"),
        State("10", "Bihar"),
        State("32", "Kerala"),
        State("01", "Jammu & Kashmir"),
        State("02", "Himachal Pradesh"),
        State("05", "Uttarakhand"),
        State("06", "Haryana"),
        State("18", "Assam")
    )

    fun getNameByCode(code: String): String {
        return list.find { it.code == code }?.name ?: "Maharashtra"
    }
}
