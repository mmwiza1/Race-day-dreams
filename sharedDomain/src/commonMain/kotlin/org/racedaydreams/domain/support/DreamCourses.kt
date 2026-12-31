package org.racedaydreams.domain.support

/**
 * What the app says about each marathon course (0.44). The line, its landmarks and their course
 * positions belong to one route version, so a journey keeps its own when a newer line is added.
 * Sources: docs/dream-route-0.44/COURSES.md.
 */
object DreamCourses {
    /** The official marathon distance. The drawn line is scaled to it and never replaces it. */
    const val METRES = 42_195.0

    /**
     * Where the course passes, along the course; not how far away the place is in a straight line.
     */
    data class Landmark(val label: String, val metres: Double)

    data class Course(
        val routeId: String,
        val name: String,
        val place: String,
        val edition: String,
        val start: String,
        val finish: String,
        val approximate: String,
        val landmarks: List<Landmark>,
    )

    private fun course(
        routeId: String,
        name: String,
        place: String,
        edition: String,
        start: String,
        finish: String,
        approximate: String,
        vararg landmarks: Pair<String, Double>,
    ) =
        Course(
            routeId,
            name,
            place,
            edition,
            start,
            finish,
            approximate,
            landmarks.map { Landmark(it.first, it.second * 1000) },
        )

    private val all =
        listOf(
            course(
                "london-2026-geo-v1",
                "London Marathon",
                "London, England",
                "2026 course",
                "Shooters Hill Road, Blackheath",
                "The Mall",
                "The published streets along real roads. London has three starts; one is drawn.",
                "Cutty Sark" to 10.6,
                "Tower Bridge" to 20.1,
                "Canary Wharf" to 30.2,
                "Big Ben" to 40.8,
            ),
            course(
                "berlin-2014-geo-v1",
                "Berlin Marathon",
                "Berlin, Germany",
                "2014 course",
                "Straße des 17. Juni",
                "Brandenburg Gate",
                "From a runner's 2014 recording. Later courses can differ a little.",
                "Victory Column" to 0.7,
                "Strausberger Platz" to 12.0,
                "Kaiser Wilhelm Memorial Church" to 34.8,
                "Potsdamer Platz" to 38.7,
                "Brandenburg Gate" to 41.9,
            ),
            course(
                "paris-2026-geo-v1",
                "Marathon de Paris",
                "Paris, France",
                "2026 course",
                "Avenue des Champs-Élysées",
                "Avenue Foch",
                "The published streets along real roads.",
                "Place de la Concorde" to 1.1,
                "Louvre" to 3.8,
                "Place de la Bastille" to 7.1,
                "Eiffel Tower, across the Seine" to 31.0,
            ),
            course(
                "tokyo-2026-geo-v1",
                "Tokyo Marathon",
                "Tokyo, Japan",
                "2026 course",
                "Tokyo Metropolitan Government Building",
                "Gyoko-dori, near Tokyo Station",
                "From a runner's 2026 recording, simplified.",
                "Kaminarimon Gate, Asakusa" to 18.3,
                "Kuramae Bridge" to 20.1,
                "Nihombashi" to 32.1,
                "Ginza" to 33.4,
                "Hibiya" to 41.1,
            ),
            course(
                "new-york-2026-geo-v1",
                "New York City Marathon",
                "New York, United States",
                "2026 course",
                "Staten Island, Verrazzano-Narrows Bridge",
                "Central Park",
                "Prepared from road centre lines. Marks can be some hundred metres off.",
                "Pulaski Bridge" to 20.5,
                "Queensboro Bridge" to 24.6,
                "Willis Avenue Bridge" to 31.4,
                "Madison Avenue Bridge" to 33.8,
            ),
        )

    /** Every course a new journey can use, in the order of the Dream Route cities. */
    fun current(): List<Course> =
        DreamRoutes.routes()
            .map { DreamRoutes.currentGeometry(it).id() }
            .map { id -> all.first { it.routeId == id } }

    /** Null for a line that no journey was ever offered on. */
    fun of(routeId: String): Course? = all.firstOrNull { it.routeId == routeId }
}
