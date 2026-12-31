package com.openauto.dash

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.google.gson.JsonParser
import com.openauto.dash.link.Destination
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale

/*
 * The places the driver goes to: home, work and the last destinations, so a
 * destination is one tap or one steering wheel button away instead of typed
 * each time. Guidance itself is the navigation app's ([NavHandoff]).
 */

/** Somewhere to be guided to. [name] is what the driver typed, or the address found for a spot on the map. */
internal data class Place(val name: String, val lat: Double, val lng: Double) {
    /** The same spot, give or take the width of a street. */
    fun sameSpot(other: Place): Boolean = distanceM(other.lat, other.lng) < SAME_SPOT_M

    fun distanceM(toLat: Double, toLng: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(toLat - lat)
        val dLng = Math.toRadians(toLng - lng)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(Math.toRadians(lat)) * Math.cos(Math.toRadians(toLat)) * Math.sin(dLng / 2) * Math.sin(dLng / 2)
        return 2 * r * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
    }

    companion object {
        const val SAME_SPOT_M = 150.0
    }
}

/**
 * A place the driver keeps: home, work, or one they added. [id] is stable for
 * the lifetime of the place ("home", "work", "custom_<millis>"), [name] is what
 * they call it, and [category] only picks its icon.
 */
internal data class SavedPlace(
    val id: String,
    val name: String,
    val lat: Double,
    val lng: Double,
    val category: String = PlaceCategories.GENERIC,
    val isBuiltIn: Boolean = false
) {
    fun asPlace(): Place = Place(name, lat, lng)
}

/** The icon a saved place gets; stored by name so a new category is one line here and one string. */
internal object PlaceCategories {
    const val HOME = "home"
    const val WORK = "work"
    const val GENERIC = "generic"
    const val GYM = "gym"
    const val SCHOOL = "school"
    const val HOSPITAL = "hospital"
    const val RESTAURANT = "restaurant"
    const val STORE = "store"

    /** The ones the driver can pick for a place they add; home and work keep their own. */
    val pickable = listOf(GENERIC, GYM, SCHOOL, HOSPITAL, RESTAURANT, STORE)

    /** An id from storage that no longer names a category still draws something. */
    fun known(category: String): String = if (category in pickable || category == HOME || category == WORK) category else GENERIC
}

internal data class Places(
    val home: Place? = null,
    val work: Place? = null,
    val customPlaces: List<SavedPlace> = emptyList(),
    /** Up to [MAX_WIDGET_PLACES] ids the map tile shows, in the order they were picked. */
    val widgetPlaceIds: List<String> = emptyList(),
    /** What the driver renamed home and work to; null keeps the translated "Home"/"Work". */
    val homeLabel: String? = null,
    val workLabel: String? = null,
    val recent: List<Place> = emptyList()
) {
    /** The same list without the destinations that are the same spot as [place]. */
    fun filterRecent(place: Place): Places = copy(recent = recent.filterNot { it.sameSpot(place) })

    /** Home, work and the custom places, as one list for the settings sheet and the tile. */
    fun allPlaces(): List<SavedPlace> = buildList {
        home?.let { add(SavedPlace(PlaceCategories.HOME, it.name, it.lat, it.lng, PlaceCategories.HOME, true)) }
        work?.let { add(SavedPlace(PlaceCategories.WORK, it.name, it.lat, it.lng, PlaceCategories.WORK, true)) }
        addAll(customPlaces)
    }

    /** The places the tile shows: [widgetPlaceIds] resolved against [allPlaces], gone ones skipped. */
    fun widgetPlaces(): List<SavedPlace> {
        if (widgetPlaceIds.isEmpty()) return emptyList()
        val byId = allPlaces().associateBy { it.id }
        return widgetPlaceIds.mapNotNull { byId[it] }.take(MAX_WIDGET_PLACES)
    }

    /** The same list with the custom place [id] passed through [change]; this when it is not there. */
    fun replaceCustom(id: String, change: (SavedPlace) -> SavedPlace): Places {
        val idx = customPlaces.indexOfFirst { it.id == id }
        if (idx == -1) return this
        val updated = customPlaces.toMutableList()
        updated[idx] = change(updated[idx])
        return copy(customPlaces = updated)
    }

    /**
     * With [place] as the latest destination: first of the list, once, and
     * not at all when it is home or work, which have their own buttons.
     */
    fun visited(place: Place): Places {
        if (home?.sameSpot(place) == true || work?.sameSpot(place) == true) return this
        return copy(recent = (listOf(place) + recent.filterNot { it.sameSpot(place) }).take(MAX_RECENT))
    }

    companion object {
        const val MAX_CUSTOM_PLACES = 4
        const val MAX_WIDGET_PLACES = 4
        const val MAX_RECENT = 6
    }
}

internal object PlacesStore {
    private const val PREFS = "places"
    private const val KEY = "places"

    private val _places = MutableStateFlow(Places())
    val places: StateFlow<Places> = _places.asStateFlow()
    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: return
        runCatching { _places.value = decode(raw) }
    }

    fun setHome(context: Context, place: Place?) = update(context) { it.copy(home = place) }

    fun setWork(context: Context, place: Place?) = update(context) { it.copy(work = place) }

    /** Guidance was started to [place]: it heads the last destinations. */
    fun visited(context: Context, place: Place) = update(context) { it.visited(place) }

    fun forgetRecent(context: Context) = update(context) { it.copy(recent = emptyList()) }

    /** One destination out of the last ones: the spot [place] is no longer a button under the map. */
    fun forgetRecent(context: Context, place: Place) = update(context) { it.filterRecent(place) }

    /** Renaming home or work only changes the label: the spot and the id stay. */
    fun renamePlace(context: Context, placeId: String, newName: String) = update(context) { places ->
        val name = newName.trim()
        if (name.isEmpty()) return@update places
        when (placeId) {
            PlaceCategories.HOME -> places.copy(homeLabel = name)
            PlaceCategories.WORK -> places.copy(workLabel = name)
            else -> places.replaceCustom(placeId) { it.copy(name = name) }
        }
    }

    /** A custom place added; ignored past [Places.MAX_CUSTOM_PLACES], with no spot, or with no name. */
    fun addCustomPlace(context: Context, name: String, lat: Double, lng: Double, category: String) = update(context) { places ->
        if (places.customPlaces.size >= Places.MAX_CUSTOM_PLACES) return@update places
        if (name.isBlank() || lat.isNaN() || lng.isNaN()) return@update places
        val newPlace = SavedPlace(
            id = "custom_${System.currentTimeMillis()}_${places.customPlaces.size}",
            name = name.trim(),
            lat = lat,
            lng = lng,
            category = PlaceCategories.known(category)
        )
        places.copy(customPlaces = places.customPlaces + newPlace)
    }

    /** An existing custom place moved, renamed or given another icon. */
    fun updateCustomPlace(context: Context, placeId: String, name: String, lat: Double, lng: Double, category: String) = update(context) { places ->
        if (name.isBlank() || lat.isNaN() || lng.isNaN()) return@update places
        places.replaceCustom(placeId) { it.copy(name = name.trim(), lat = lat, lng = lng, category = PlaceCategories.known(category)) }
    }

    /** Home and work are never removed this way; they are cleared from their own editor. */
    fun removeCustomPlace(context: Context, placeId: String) = update(context) { places ->
        if (placeId == PlaceCategories.HOME || placeId == PlaceCategories.WORK) return@update places
        if (places.customPlaces.none { it.id == placeId }) return@update places
        places.copy(
            customPlaces = places.customPlaces.filterNot { it.id == placeId },
            widgetPlaceIds = places.widgetPlaceIds - placeId
        )
    }

    /** Adds [placeId] to the tile's places, or takes it out; keeps at most [Places.MAX_WIDGET_PLACES]. */
    fun toggleWidgetPlace(context: Context, placeId: String) = update(context) { places ->
        val ids = if (placeId in places.widgetPlaceIds) {
            places.widgetPlaceIds - placeId
        } else if (places.widgetPlaceIds.size >= Places.MAX_WIDGET_PLACES) {
            places.widgetPlaceIds
        } else {
            places.widgetPlaceIds + placeId
        }
        places.copy(widgetPlaceIds = ids)
    }

    @Synchronized
    private fun update(context: Context, change: (Places) -> Places) {
        load(context)
        val next = change(_places.value)
        if (next == _places.value) return
        _places.value = next
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, encode(next)).apply()
    }

    internal fun encode(p: Places): String = JSONObject().apply {
        p.home?.let { put("home", json(it)) }
        p.work?.let { put("work", json(it)) }
        p.homeLabel?.let { put("homeLabel", it) }
        p.workLabel?.let { put("workLabel", it) }
        put("customPlaces", JSONArray().apply { p.customPlaces.forEach { put(json(it)) } })
        put("widgetPlaceIds", JSONArray().apply { p.widgetPlaceIds.forEach { put(it) } })
        // The single id an older build understands; it shows that one place instead of none.
        p.widgetPlaceIds.firstOrNull()?.let { put("selectedPlaceId", it) }
        put("recent", JSONArray().apply { p.recent.forEach { put(json(it)) } })
    }.toString()

    internal fun decode(raw: String): Places {
        val o = JSONObject(raw)
        val custom = o.optJSONArray("customPlaces")
        val recent = o.optJSONArray("recent")
        val widgetIds = o.optJSONArray("widgetPlaceIds")
            ?.let { arr -> (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotEmpty() } }
        return Places(
            home = o.optJSONObject("home")?.let(::place),
            work = o.optJSONObject("work")?.let(::place),
            customPlaces = if (custom == null) emptyList() else (0 until custom.length()).mapNotNull { i -> custom.optJSONObject(i)?.let(::savedPlace) },
            widgetPlaceIds = widgetIds
                ?: listOfNotNull(o.optString("selectedPlaceId").takeIf { it.isNotEmpty() }),
            homeLabel = o.optString("homeLabel").takeIf { it.isNotBlank() },
            workLabel = o.optString("workLabel").takeIf { it.isNotBlank() },
            recent = if (recent == null) emptyList() else (0 until recent.length()).mapNotNull { i -> recent.optJSONObject(i)?.let(::place) }
        )
    }

    private fun json(p: Place) = JSONObject().put("name", p.name).put("lat", p.lat).put("lng", p.lng)

    private fun json(sp: SavedPlace) = JSONObject().put("id", sp.id).put("name", sp.name).put("lat", sp.lat).put("lng", sp.lng).put("category", sp.category).put("isBuiltIn", sp.isBuiltIn)

    private fun place(o: JSONObject): Place? {
        val lat = o.optDouble("lat", Double.NaN)
        val lng = o.optDouble("lng", Double.NaN)
        if (lat.isNaN() || lng.isNaN()) return null
        return Place(o.optString("name"), lat, lng)
    }

    private fun savedPlace(o: JSONObject): SavedPlace? {
        val lat = o.optDouble("lat", Double.NaN)
        val lng = o.optDouble("lng", Double.NaN)
        if (lat.isNaN() || lng.isNaN()) return null
        val id = o.optString("id").takeIf { it.isNotEmpty() } ?: return null
        return SavedPlace(
            id = id,
            name = o.optString("name"),
            lat = lat,
            lng = lng,
            category = PlaceCategories.known(o.optString("category")),
            isBuiltIn = o.optBoolean("isBuiltIn", false)
        )
    }
}

/** Addresses to positions and back, from OpenStreetMap's Nominatim (free, no key). Call off the main thread. */
internal object PlaceSearch {
    private const val SEARCH_URL = "https://nominatim.openstreetmap.org/search"
    private const val REVERSE_URL = "https://nominatim.openstreetmap.org/reverse"
    // Nominatim's policy asks for a way to reach the app's author: the same name as for Overpass.
    private const val USER_AGENT = OVERPASS_AGENT

    /**
     * The first place found for [query], under the name typed; null when nothing
     * matches. Throws when offline. With [nearLat]/[nearLng], places around there
     * come first (a shop's name alone would otherwise find the one in another town).
     */
    fun find(query: String, nearLat: Double? = null, nearLng: Double? = null): Place? {
        return findAll(query, nearLat, nearLng).firstOrNull()
    }

    /**
     * Returns up to [limit] places found for [query]. Throws when offline.
     * With [nearLat]/[nearLng], places around there come first.
     */
    fun findAll(query: String, nearLat: Double? = null, nearLng: Double? = null, limit: Int = 5): List<Place> {
        // A soft viewbox (no bounded=1): places around the car rank first, but a gym or
        // shop across town is still reachable. A hard box made those say "not found".
        val around = if (nearLat != null && nearLng != null) {
            String.format(Locale.US, "&viewbox=%.4f,%.4f,%.4f,%.4f", nearLng - 0.25, nearLat + 0.18, nearLng + 0.25, nearLat - 0.18)
        } else ""
        val nearby = search(query, around, limit)
        // Nothing around the car: ask again with no preference at all, country-wide.
        return if (nearby.isEmpty() && around.isNotEmpty()) search(query, "", limit) else nearby
    }

    /** One Nominatim call. [extra] holds the optional location preference. Throws when offline. */
    private fun search(query: String, extra: String, limit: Int): List<Place> {
        val url = "$SEARCH_URL?format=json&limit=$limit&countrycodes=mx&q=" + URLEncoder.encode(query, "UTF-8") + extra
        android.util.Log.d("PlaceSearch", "Searching: query='$query' url=$url")
        val request = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
        Http.client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val arr = JsonParser.parseString(resp.body?.string() ?: return emptyList()).asJsonArray
            if (arr.size() == 0) return emptyList()
            return arr.mapNotNull { o ->
                val obj = o.asJsonObject
                // An answer without a position is "not found", not "offline" (a throw here reads as the latter).
                val lat = obj.get("lat")?.asString?.toDoubleOrNull() ?: return@mapNotNull null
                val lon = obj.get("lon")?.asString?.toDoubleOrNull() ?: return@mapNotNull null
                val displayName = obj.get("display_name")?.asString ?: query
                android.util.Log.d("PlaceSearch", "Found: '$displayName' lat=$lat, lon=$lon")
                Place(displayName, lat, lon)
            }
        }
    }

    /** "12 Rue de Rivoli, Paris" for a spot picked on the map; null when it has no address or offline. */
    fun nameOf(lat: Double, lng: Double): String? = runCatching {
        val url = String.format(Locale.US, "%s?format=json&zoom=18&lat=%.6f&lon=%.6f", REVERSE_URL, lat, lng)
        val request = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
        Http.client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return null
            shortAddress(resp.body?.string() ?: return null)
        }
    }.getOrNull()

    /** House number and street, then the town, out of Nominatim's answer: short enough for a button. */
    internal fun shortAddress(json: String): String? {
        val a = JSONObject(json).optJSONObject("address") ?: return null
        fun first(vararg keys: String) = keys.firstNotNullOfOrNull { k -> a.optString(k).trim().takeIf { it.isNotEmpty() } }
        val street = first("road", "pedestrian", "footway", "square", "hamlet")
        val number = first("house_number")
        val town = first("city", "town", "village", "municipality", "county")
        val line = listOfNotNull(number, street).joinToString(" ")
        return listOf(line, town.orEmpty()).filter { it.isNotBlank() }.joinToString(", ").takeIf { it.isNotBlank() }
    }

    /** What to call a spot with no address: its position, as a map app writes it. */
    fun coordinates(lat: Double, lng: Double): String = String.format(Locale.US, "%.4f, %.4f", lat, lng)
}

/**
 * Hands a destination to the navigation app, which does the guidance: the app
 * the driver uses (the one the unit's NAVI key opens, on the QF firmware), else
 * Google Maps, else Waze, else whatever map app answers. Free intents, no key.
 */
internal object NavHandoff {
    const val MAPS = "com.google.android.apps.maps"
    const val WAZE = "com.waze"

    /** Which of the two is asked first: [preferred] when it is one of them and installed, else Maps, else Waze. */
    internal fun order(preferred: String?, mapsInstalled: Boolean, wazeInstalled: Boolean): List<String> {
        val installed = listOfNotNull(MAPS.takeIf { mapsInstalled }, WAZE.takeIf { wazeInstalled })
        return installed.sortedByDescending { it == preferred }
    }

    /**
     * Where guidance was last started from here, and when, for "On my way"
     * ([OnMyWay]): the navigation app's notification says the next turn and
     * the arrival time, never the destination.
     */
    @Volatile var destination: Pair<String, Long>? = null
        private set

    /** Where guidance was last started to, for the second screen's shadow route ([ShadowRoute]). */
    data class Target(val name: String, val lat: Double?, val lng: Double?, val query: String?, val at: Long, val fromApp: Boolean = false)

    private val _handedOff = kotlinx.coroutines.flow.MutableStateFlow<Target?>(null)
    val handedOff: kotlinx.coroutines.flow.StateFlow<Target?> = _handedOff

    /**
     * A destination read off the navigation app's own screen ([MapsScreen]):
     * not started from here, but known all the same, so the second screen's
     * shadow route can follow it. Looked up by its words near the car.
     */
    fun noticed(name: String) {
        if (name.isBlank()) return
        val current = _handedOff.value
        if (current?.query == name && System.currentTimeMillis() - current.at < 10 * 60_000L) return
        // The app's own records ([WazeDestination]) know better than words off its screen.
        if (current?.fromApp == true && NavDirections.running.value != null) return
        _handedOff.value = Target(name, null, null, name, System.currentTimeMillis())
    }

    /** A destination read from the navigation app's own records ([WazeDestination]), with its exact position. */
    fun fromApp(name: String, lat: Double, lng: Double) {
        _handedOff.value = Target(name, lat, lng, null, System.currentTimeMillis(), fromApp = true)
    }

    /** The driver ended the trip: nothing leads there any more. */
    fun ended() {
        _handedOff.value = null
    }

    private fun heading(to: String, lat: Double? = null, lng: Double? = null, query: String? = null) {
        if (to.isNotBlank()) destination = to to System.currentTimeMillis()
        _handedOff.value = Target(to.ifBlank { query.orEmpty() }, lat, lng, query, System.currentTimeMillis())
    }

    /**
     * The navigation app the driver uses: the one the unit's NAVI key opens when
     * it is Maps or Waze, else Maps, else Waze; null with neither installed.
     */
    fun preferredApp(context: Context): String? =
        order(KeyTargets.targets.value[KeyTargets.Key.NAVI], isPackageInstalled(context, MAPS), isPackageInstalled(context, WAZE)).firstOrNull()

    /** Starts guidance to ([lat], [lng]); false when no app on the unit can. */
    fun start(context: Context, lat: Double, lng: Double, label: String = ""): Boolean {
        heading(label, lat, lng)
        InAppNav.handOver()
        for (app in apps(context)) {
            val uri = if (app == WAZE) String.format(Locale.US, "waze://?ll=%.6f,%.6f&navigate=yes", lat, lng)
            else String.format(Locale.US, "google.navigation:q=%.6f,%.6f&mode=d", lat, lng)
            if (open(context, app, uri)) return true
        }
        val geo = Uri.parse(String.format(Locale.US, "geo:%.6f,%.6f?q=%.6f,%.6f(%s)", lat, lng, lat, lng, Uri.encode(label)))
        return context.launchSafely(Intent(Intent.ACTION_VIEW, geo))
    }

    /** Guidance to [place], which then heads the last destinations. */
    fun start(context: Context, place: Place): Boolean {
        val started = start(context, place.lat, place.lng, place.name)
        if (started) PlacesStore.visited(context, place)
        return started
    }

    /**
     * Guidance to what [query] names (an address, a place's name), which the
     * navigation app looks up itself; false when no app on the unit can.
     */
    fun startQuery(context: Context, query: String): Boolean {
        heading(query, query = query)
        InAppNav.handOver()
        for (app in apps(context)) {
            if (open(context, app, queryUri(app, query))) return true
        }
        return context.launchSafely(Intent(Intent.ACTION_VIEW, Uri.parse(queryUri(null, query))))
    }

    /**
     * Guidance in Google Maps through a stop at ([lat], [lng]) and then on to
     * [to], the destination under way; false when Maps isn't installed, the
     * destination has neither position nor words, or Maps refused the link.
     * Maps' own directions link ([viaUri]): Waze has no way to be given a stop.
     */
    fun startVia(context: Context, lat: Double, lng: Double, to: Target): Boolean {
        val uri = viaUri(lat, lng, to) ?: return false
        if (MAPS !in apps(context)) return false
        return open(context, MAPS, uri)
    }

    /** Maps' directions link to [to] with one stop at ([lat], [lng]), guidance started at once; null when [to] can't be named. */
    internal fun viaUri(lat: Double, lng: Double, to: Target): String? {
        val toLat = to.lat
        val toLng = to.lng
        val dest = if (toLat != null && toLng != null) String.format(Locale.US, "%.6f,%.6f", toLat, toLng)
        else to.query?.takeIf { it.isNotBlank() } ?: to.name.takeIf { it.isNotBlank() } ?: return null
        fun enc(s: String) = URLEncoder.encode(s.trim(), "UTF-8").replace("+", "%20")
        return "https://www.google.com/maps/dir/?api=1&destination=${enc(dest)}" +
            "&waypoints=${enc(String.format(Locale.US, "%.6f,%.6f", lat, lng))}&travelmode=driving&dir_action=navigate"
    }

    /** How [app] (null: any map app) is asked to guide to [query]. */
    internal fun queryUri(app: String?, query: String): String {
        // Uri.encode's form (%20, not +): each app reads it back the same way.
        val q = URLEncoder.encode(query.trim(), "UTF-8").replace("+", "%20")
        return when (app) {
            WAZE -> "waze://?q=$q&navigate=yes"
            MAPS -> "google.navigation:q=$q&mode=d"
            else -> "geo:0,0?q=$q"
        }
    }

    /**
     * Guidance to [name] and says so, as a steering wheel button would: to its
     * position when known (it then heads the last destinations), else to
     * [query] looked up by the navigation app.
     */
    fun go(context: Context, name: String, lat: Double?, lng: Double?, query: String?) {
        val started = when {
            lat != null && lng != null -> start(context, Place(name.ifBlank { PlaceSearch.coordinates(lat, lng) }, lat, lng))
            !query.isNullOrBlank() -> startQuery(context, query)
            else -> return
        }
        val spoken = name.ifBlank { query.orEmpty() }.ifBlank { if (lat != null && lng != null) PlaceSearch.coordinates(lat, lng) else "" }
        if (started) HandsFree.say(context, R.string.phone_guidance_to, spoken) else HandsFree.say(context, R.string.places_no_nav_app)
    }

    /**
     * A place shared on the phone ([Destination]): guidance starts at once, even
     * on the move (the passenger sent it), and only a spoken line confirms it.
     */
    fun fromPhone(context: Context, destination: Destination) =
        go(context, destination.label, destination.lat, destination.lng, destination.query)

    /**
     * Guidance [uri] in [app]: inside its dashboard tile when it runs in one,
     * so the map stays where the driver put it, else opened as usual.
     */
    private fun open(context: Context, app: String, uri: String): Boolean {
        if (app == WAZE) NavDirections.wazeSent()
        return EmbeddedApp.openInside(app, Intent(Intent.ACTION_VIEW, Uri.parse(uri))) ||
            openInWindow(context, app, uri) ||
            context.launchSafely(Intent(Intent.ACTION_VIEW, Uri.parse(uri)).setPackage(app))
    }

    /**
     * [app] docked in a window tile ([PipAnchor]): guidance goes to that
     * window, same place and size. This ROM may still open it full screen:
     * it is then put back into its window by the window manager ([backInWindow]).
     * Never by pressing Back, which Maps reads as "quit the navigation?".
     */
    private fun openInWindow(context: Context, app: String, uri: String): Boolean {
        val status = PipAnchor.statusOf(app).value
        val at = status.windowBounds?.takeIf { status.docked } ?: return false
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).setPackage(app).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val options = ActivityOptions.makeBasic().setLaunchBounds(Rect(at.left, at.top, at.right, at.bottom))
        runCatching {
            ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType).invoke(options, WINDOWING_MODE_FREEFORM)
        }
        if (runCatching { context.startActivity(intent, options.toBundle()) }.isFailure) return false
        windowScope.launch { backInWindow(context.applicationContext, app, at) }
        return true
    }

    /** For a few seconds after [openInWindow]: [app] found full screen in front goes back into its window at [at]. */
    private suspend fun backInWindow(context: Context, app: String, at: ScreenRect) {
        repeat(WINDOW_CHECKS) {
            delay(WINDOW_CHECK_MS)
            DockShell.forgetListing()
            val listing = runCatching { DockShell.listStacks(context) }.getOrNull() ?: return
            WindowListing.fullscreenInFront(listing, app, context.packageName) ?: return@repeat
            // Android 10 can't switch a task's mode by command; started again as a
            // window, the running task moves into one, guidance and all (the way the
            // window tile brings it back).
            Log.i("NavHandoff", "$app came up full screen: back into its window")
            SplitLauncher.launchFreeform(context, app, Rect(at.left, at.top, at.right, at.bottom))
            PipAnchor.pollAgainSoon()
            return
        }
    }

    private val windowScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private const val WINDOW_CHECKS = 10
    private const val WINDOW_CHECK_MS = 300L

    /** WindowConfiguration.WINDOWING_MODE_FREEFORM (@hide). */
    private const val WINDOWING_MODE_FREEFORM = 5

    /**
     * The navigation apps to ask, in order, noting that the driver asked. One
     * running inside a dashboard tile goes first: that's the map on screen.
     */
    private fun apps(context: Context): List<String> {
        KeyTargets.refresh()
        val preferred = KeyTargets.targets.value[KeyTargets.Key.NAVI]
        // The driver asked for it: the app opening full screen is not the unit's doing (EmbeddedApp, PipAnchor).
        EmbeddedApp.userActed()
        PipAnchor.noteUserTouch()
        val apps = order(preferred, isPackageInstalled(context, MAPS), isPackageInstalled(context, WAZE))
        return apps.sortedByDescending { EmbeddedApp.holds(it) }
    }
}
