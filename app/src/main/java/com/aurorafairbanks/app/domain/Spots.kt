package com.aurorafairbanks.app.domain

data class Spot(
    val name: String,
    val distance: String,
    val drive: String,
    val elevation: String?,
    val about: String,
    val tags: List<String>,
    val mapsQuery: String,
)

/** Darker viewing spots around Fairbanks. Drive times are approximate and assume good roads. */
object Spots {
    val all = listOf(
        Spot(
            name = "Creamer's Field",
            distance = "In town",
            drive = "~10 min",
            elevation = null,
            about = "Migratory waterfowl refuge with wide open fields close to town. The quickest way to get away from street lights.",
            tags = listOf("Easy access", "Some town glow"),
            mapsQuery = "Creamer's Field Migratory Waterfowl Refuge, Fairbanks, AK",
        ),
        Spot(
            name = "Cleary Summit",
            distance = "20 mi north, Steese Hwy",
            drive = "~35 min",
            elevation = "2,233 ft",
            about = "Popular hilltop with several pull-outs from about mile 16.5 to the summit, and wide views over the Tanana Valley and White Mountains.",
            tags = listOf("AWD/4WD in winter", "Steep road"),
            mapsQuery = "Cleary Summit, Alaska",
        ),
        Spot(
            name = "Murphy Dome",
            distance = "25 mi northwest",
            drive = "~40 min",
            elevation = "2,877 ft",
            about = "The highest point close to Fairbanks, with a near-360° view of the horizon.",
            tags = listOf("Gravel, sharp turns", "Check it's plowed"),
            mapsQuery = "Murphy Dome, Alaska",
        ),
        Spot(
            name = "Chena Lake Recreation Area",
            distance = "Just past North Pole",
            drive = "~30 min",
            elevation = null,
            about = "A 2,000-acre park with lake views and wooded trails that's easy to reach.",
            tags = listOf("Easy access", "Lake views"),
            mapsQuery = "Chena Lake Recreation Area, North Pole, AK",
        ),
        Spot(
            name = "Chena Hot Springs Road",
            distance = "Miles 27–58",
            drive = "~40–75 min",
            elevation = null,
            about = "Long, dark stretch with several public-use sites where you can pull off and scan the sky.",
            tags = listOf("Very dark skies", "Spotty cell service"),
            mapsQuery = "Chena River State Recreation Area, Alaska",
        ),
        Spot(
            name = "Chena Hot Springs Resort",
            distance = "60 mi east",
            drive = "~90 min",
            elevation = null,
            about = "Watch for the aurora while soaking in natural hot springs. Worth an overnight stay.",
            tags = listOf("Plan a night stay", "Long winter drive"),
            mapsQuery = "Chena Hot Springs Resort, Alaska",
        ),
    )

    val safetyTips = listOf(
        "Cell service can be patchy outside town, so download offline maps first.",
        "AWD or 4WD is recommended on snowy roads. Watch for moose on or near the road.",
        "Scout spots in daylight so you know where to park safely after dark.",
    )
}
