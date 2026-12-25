package id.ac.uai.galerikampus.data.model

/** Model domain yang dipakai ViewModel/UI (bukan DTO Retrofit). */
data class Album(
    val id: Int,
    val userId: Int,
    val title: String,
)

data class Photo(
    val id: Int,
    val albumId: Int,
    val title: String,
    val thumbnailUrl: String,
    val url: String,
)
