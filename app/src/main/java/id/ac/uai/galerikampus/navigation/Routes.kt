package id.ac.uai.galerikampus.navigation

import id.ac.uai.galerikampus.ui.detail.AlbumDetailViewModel

object Routes {
    // AuthGraph
    const val SIGN_IN = "auth/sign-in"

    // MainGraph (protected)
    const val ALBUMS = "albums"
    const val ALBUM_DETAIL = "album/{${AlbumDetailViewModel.ARG_ALBUM_ID}}"
    const val ACCOUNT = "account"

    // P11
    const val EVENTS = "events"
    const val ARG_EVENT_ID = "eventId"
    const val LOCATION = "location/{$ARG_EVENT_ID}"

    fun location(eventId: String) = "location/$eventId"

    fun albumDetail(albumId: Int) = "album/$albumId"

    /** Deep link ke halaman protected, mis. adb: galerikampus://album/3 */
    const val DEEP_LINK_ALBUM = "galerikampus://album/{${AlbumDetailViewModel.ARG_ALBUM_ID}}"
}
