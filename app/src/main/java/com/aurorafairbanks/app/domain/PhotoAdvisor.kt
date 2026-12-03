package com.aurorafairbanks.app.domain

data class PhotoAdvice(
    val headline: String,
    val iso: String,
    val aperture: String,
    val shutter: String,
    val whiteBalance: String,
    val focus: String,
    val pixelTips: List<String>,
    val fieldTips: List<String>,
)

/** Starting-point camera settings for tonight, based on expected aurora strength and moonlight. */
object PhotoAdvisor {
    fun advise(kp: Double?, moonIllum: Double, moonUp: Boolean, feelsF: Int?): PhotoAdvice {
        val k = kp ?: 2.0
        var isoLow: Int
        var isoHigh: Int
        val shutter: String
        val headline: String
        when {
            k >= 4.5 -> {
                isoLow = 800; isoHigh = 1600; shutter = "1–4 s"
                headline = "Bright, fast-moving aurora likely. Keep exposures short so the curtains stay sharp."
            }
            k >= 2.5 -> {
                isoLow = 1600; isoHigh = 3200; shutter = "4–10 s"
                headline = "Moderate aurora likely. Medium exposures balance brightness and detail."
            }
            else -> {
                isoLow = 3200; isoHigh = 6400; shutter = "10–20 s"
                headline = "Faint aurora likely. Longer exposures pull out the glow your eyes may miss."
            }
        }
        val brightMoon = moonUp && moonIllum >= 0.5
        if (brightMoon) {
            isoLow /= 2; isoHigh /= 2
        }
        val iso = "ISO $isoLow–$isoHigh" + if (brightMoon) " (lowered for bright moon)" else ""

        val pixelTips = listOf(
            "Open Camera and switch to Night Sight. On a tripod or resting on something steady, it can switch to Astrophotography for longer captures.",
            "The 1× main camera (f/1.68) gathers the most light. Switch to 0.5× ultrawide (123°) when the aurora fills the sky.",
            "If the curtains look smeared, choose a shorter capture time in Night Sight.",
            "Turn the flash off and use a 3-second timer so tapping the shutter doesn't shake the phone.",
            "Try Astrophotography timelapse to record the aurora moving.",
        )
        val fieldTips = buildList {
            if (feelsF != null && feelsF < 10) {
                add("It may feel like $feelsF°F. Batteries drain fast in the cold, so keep your phone and spare batteries in an inside pocket until you shoot.")
            } else {
                add("Batteries drain faster in the cold. Keep a spare warm in an inside pocket.")
            }
            add("Before going back inside, seal your camera in a zip bag so condensation forms on the bag, not the lens.")
            add("Bring a headlamp with a red light to protect your night vision.")
            add("Scout your spot in daylight and set focus to infinity before dark.")
            if (brightMoon) add("The moon is bright tonight. Use it to light the landscape, and keep it out of the frame.")
        }
        return PhotoAdvice(
            headline = headline,
            iso = iso,
            aperture = "Widest your lens allows (f/1.4–f/2.8)",
            shutter = shutter,
            whiteBalance = "3500–4000 K",
            focus = "Manual, at infinity (test on a bright star)",
            pixelTips = pixelTips,
            fieldTips = fieldTips,
        )
    }
}
