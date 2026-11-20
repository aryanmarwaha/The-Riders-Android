package com.theriders.data.repository.google

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.maps.model.LatLng
import com.google.android.libraries.places.api.model.AutocompleteSessionToken
import com.google.android.libraries.places.api.model.CircularBounds
import com.google.android.libraries.places.api.net.FetchPlaceRequest
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest
import com.google.android.libraries.places.api.net.PlacesClient
import com.theriders.data.buildconfig.MapsConfig
import com.theriders.domain.common.DomainResult
import com.theriders.domain.model.createride.CreateRideError
import com.theriders.domain.model.createride.GeoPoint
import com.theriders.domain.model.createride.Place
import com.theriders.domain.model.createride.PlaceSuggestion
import com.theriders.domain.repository.CreateRideOutcome
import com.theriders.domain.repository.PlacesRepository
import dagger.Lazy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.resume
import com.google.android.libraries.places.api.model.Place as GooglePlace

/**
 * Places (New) autocomplete + details with one session token per search (billed as a single session), fused
 * location for "Use my current location" and the platform Geocoder for dropped pins.
 * Unnamed places (pins, current location without an address) get an empty [Place.name]; the UI labels them.
 */
class PlacesRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val config: MapsConfig,
    private val placesClient: Lazy<PlacesClient>,
) : PlacesRepository {

    private var sessionToken: AutocompleteSessionToken? = null

    override suspend fun autocomplete(
        query: String,
        near: GeoPoint?
    ): CreateRideOutcome<List<PlaceSuggestion>> =
        placesCall {
            val token =
                sessionToken ?: AutocompleteSessionToken.newInstance().also { sessionToken = it }
            val request = FindAutocompletePredictionsRequest.builder()
                .setQuery(query)
                .setSessionToken(token)
                .apply {
                    near?.let {
                        setLocationBias(
                            CircularBounds.newInstance(
                                LatLng(
                                    it.lat,
                                    it.lng
                                ), BIAS_RADIUS_M
                            )
                        )
                    }
                }
                .build()
            placesClient.get().findAutocompletePredictions(request)
                .await().autocompletePredictions.map {
                PlaceSuggestion(
                    placeId = it.placeId,
                    primaryText = it.getPrimaryText(null).toString(),
                    secondaryText = it.getSecondaryText(null).toString()
                        .takeIf { text -> text.isNotBlank() },
                )
            }
        }

    override suspend fun resolve(suggestion: PlaceSuggestion): CreateRideOutcome<Place> =
        placesCall {
            val request = FetchPlaceRequest.builder(suggestion.placeId, PLACE_FIELDS)
                .apply { sessionToken?.let { setSessionToken(it) } }
                .build()
            sessionToken = null // a details call ends the billing session
            val place = placesClient.get().fetchPlace(request).await().place
            val location = place.location ?: throw IllegalStateException("Place has no location")
            Place(
                placeId = place.id ?: suggestion.placeId,
                name = place.displayName ?: suggestion.primaryText,
                address = place.formattedAddress ?: suggestion.secondaryText,
                location = GeoPoint(location.latitude, location.longitude),
            )
        }

    @SuppressLint("MissingPermission") // checked by hasLocationPermission()
    override suspend fun currentLocation(): CreateRideOutcome<Place> {
        if (!hasLocationPermission()) return DomainResult.Failure(CreateRideError.LocationUnavailable)
        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val cancel = CancellationTokenSource()
            val location =
                client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancel.token)
                    .await()
                    ?: client.lastLocation.await()
                    ?: return DomainResult.Failure(CreateRideError.LocationUnavailable)
            val point = GeoPoint(location.latitude, location.longitude)
            val address = reverseGeocode(point)
            DomainResult.Success(
                Place(
                    null,
                    address?.shortName().orEmpty(),
                    address?.getAddressLine(0),
                    point
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            DomainResult.Failure(CreateRideError.LocationUnavailable)
        } catch (e: Exception) {
            DomainResult.Failure(CreateRideError.LocationUnavailable)
        }
    }

    override suspend fun placeAt(point: GeoPoint): CreateRideOutcome<Place> {
        val address = reverseGeocode(point)
        return DomainResult.Success(
            Place(
                null,
                address?.shortName().orEmpty(),
                address?.getAddressLine(0),
                point
            )
        )
    }

    private suspend fun <T> placesCall(block: suspend () -> T): CreateRideOutcome<T> {
        if (!config.isConfigured) return DomainResult.Failure(CreateRideError.Unknown("GOOGLE_MAPS_API_KEY is not set"))
        return try {
            DomainResult.Success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiException) {
            DomainResult.Failure(
                if (e.statusCode == CommonStatusCodes.NETWORK_ERROR || e.statusCode == CommonStatusCodes.TIMEOUT) {
                    CreateRideError.Network
                } else {
                    CreateRideError.Unknown(e.message)
                }
            )
        } catch (e: IOException) {
            DomainResult.Failure(CreateRideError.Network)
        } catch (e: Exception) {
            DomainResult.Failure(CreateRideError.Unknown(e.message))
        }
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED

    /** Best effort: null when there's no geocoder backend, no network or no result. */
    private suspend fun reverseGeocode(point: GeoPoint): Address? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.getDefault())
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(
                        point.lat,
                        point.lng,
                        1,
                        object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) {
                                cont.resume(addresses.firstOrNull())
                            }

                            override fun onError(errorMessage: String?) {
                                cont.resume(null)
                            }
                        })
                }
            } else {
                withContext(Dispatchers.IO) {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(point.lat, point.lng, 1)?.firstOrNull()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    private fun Address.shortName(): String =
        listOfNotNull(
            featureName?.takeUnless { it == subThoroughfare },
            thoroughfare,
            subLocality,
            locality
        )
            .firstOrNull { it.isNotBlank() }
            .orEmpty()

    private companion object {
        const val BIAS_RADIUS_M = 50_000.0
        val PLACE_FIELDS = listOf(
            GooglePlace.Field.ID,
            GooglePlace.Field.DISPLAY_NAME,
            GooglePlace.Field.FORMATTED_ADDRESS,
            GooglePlace.Field.LOCATION,
        )
    }
}
