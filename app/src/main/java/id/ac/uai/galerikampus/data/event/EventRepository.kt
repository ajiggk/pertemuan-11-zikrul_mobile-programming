package id.ac.uai.galerikampus.data.event

/**
 * Data kontekstual NON-sensitif sesuai NIM digit 4: nama event + pin lokasi event.
 * Pin event adalah koordinat perkiraan area kampus (data dummy), bukan lokasi pengguna.
 */
data class CampusEvent(
    val id: String,
    val name: String,
    val venue: String,
    val schedule: String,
    val pinLatitude: Double,
    val pinLongitude: Double,
)

interface EventRepository {
    fun getEvents(): List<CampusEvent>
    fun getEvent(id: String): CampusEvent?
}

class StaticEventRepository : EventRepository {

    private val events = listOf(
        CampusEvent(
            id = "seminar-informatika",
            name = "Seminar Nasional Informatika",
            venue = "Auditorium Kampus UAI",
            schedule = "Sabtu, 09.00–12.00 WIB",
            pinLatitude = -6.2355,
            pinLongitude = 106.7996,
        ),
        CampusEvent(
            id = "lomba-uiux",
            name = "Lomba Desain UI/UX FST",
            venue = "Lab Komputer FST UAI",
            schedule = "Senin, 13.00–16.00 WIB",
            pinLatitude = -6.2351,
            pinLongitude = 106.8001,
        ),
        CampusEvent(
            id = "pameran-karya",
            name = "Pameran Karya Mahasiswa",
            venue = "Area Masjid Agung Al Azhar",
            schedule = "Rabu, 10.00–15.00 WIB",
            pinLatitude = -6.2349,
            pinLongitude = 106.7988,
        ),
    )

    override fun getEvents(): List<CampusEvent> = events

    override fun getEvent(id: String): CampusEvent? = events.firstOrNull { it.id == id }
}
