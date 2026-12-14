package dev.abhishekan.pulse
import android.animation.ValueAnimator
import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.os.Build
import android.os.ParcelFileDescriptor
import android.text.format.Formatter
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.core.content.FileProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import dev.abhishekan.pulse.core.data.AndroidReceiptFiles
import dev.abhishekan.pulse.core.data.EncryptedSessionStore
import dev.abhishekan.pulse.core.data.PulseAuthRepository
import dev.abhishekan.pulse.core.data.PulseDashboardRepository
import dev.abhishekan.pulse.core.data.PulseGarageRepository
import dev.abhishekan.pulse.core.data.PulseNotificationsRepository
import dev.abhishekan.pulse.core.data.PulseProfileRepository
import dev.abhishekan.pulse.core.data.di.dataModule
import dev.abhishekan.pulse.core.domain.repository.AuthRepository
import dev.abhishekan.pulse.core.domain.repository.DashboardRepository
import dev.abhishekan.pulse.core.domain.repository.GarageRepository
import dev.abhishekan.pulse.core.domain.repository.NotificationsRepository
import dev.abhishekan.pulse.core.domain.repository.ProfileRepository
import dev.abhishekan.pulse.core.domain.repository.VehicleCatalogRepository
import dev.abhishekan.pulse.core.network.GarageApi
import dev.abhishekan.pulse.core.network.NetworkConfig
import dev.abhishekan.pulse.core.network.PersistentSessionCookies
import dev.abhishekan.pulse.core.network.PulseApi
import dev.abhishekan.pulse.core.network.pulseHttpClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.koin.core.context.GlobalContext
import org.koin.core.context.loadKoinModules
import org.koin.core.context.unloadKoinModules
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.File
import java.io.IOException
import java.time.Clock

/** Test-only HTTP fixtures use production session, repositories, file I/O and navigation. */
class GarageDeviceTest {
    @get:Rule val compose = createEmptyComposeRule()
    private var scenario: ActivityScenario<MainActivity>? = null
    private lateinit var overrides: Module
    private lateinit var client: HttpClient
    private lateinit var store: EncryptedSessionStore

    @Volatile private var historyResponseGate: CompletableDeferred<Unit>? = null

    private val vehicles = linkedMapOf(1L to "Comet")
    private val vehicleDetails = mutableMapOf<Long, JsonObject>()
    private val fuel = linkedMapOf<Long, JsonObject>()
    private val care = linkedMapOf<Long, JsonObject>()
    private val reminderSettings = linkedMapOf<String, JsonObject>()
    private val air = linkedMapOf<Long, JsonObject>()
    private val receipts = linkedMapOf<Long, JsonObject>()
    private var pressure: JsonObject =
        buildJsonObject {
            put("front_tire_pressure_solo", 28)
            put("rear_tire_pressure_solo", 32)
        }
    private var efficiencyFixture =
        """{"petrol":{"total_cost":250.25,"total_volume":2.5,"average_km_per_litre":null}}"""
    private var next = 100L

    @Volatile private var offline = false

    @Volatile private var catalogOffline = false
    private var existingKind = "motorcycle"

    @Volatile private var loseSave = false

    @Volatile private var storageError = false
    private var upcomingFixture = """[
      {"kind":"engine_oil","status":"no_history"},
      {"kind":"tire_pressure","status":"no_history"},
      {"kind":"general_service","status":"no_history"}
    ]"""
    private var mutations = 0
    private var storageCookie: String? = null
    private val monitors = mutableListOf<Instrumentation.ActivityMonitor>()

    private fun obj(raw: String) = Json.parseToJsonElement(raw).jsonObject

    private fun history(vehicle: Long = 1) =
        buildJsonObject {
            put("vehicle_name", vehicles[vehicle] ?: "Comet")
            put("kind", vehicleDetails[vehicle]?.get("kind") ?: JsonPrimitive(existingKind))
            listOf("catalog_id", "make_name", "model_name", "fuel_types").forEach { key ->
                vehicleDetails[vehicle]?.get(key)?.let { put(key, it) }
            }
            if (vehicleDetails[vehicle]?.get("fuel_types") == null) put("fuel_types", JsonArray(listOf(JsonPrimitive("petrol"))))
            pressure.forEach { (k, v) -> put(k, v) }
            put("fuel_fillups", JsonArray(fuel.values.toList()))
            put("air_fills", JsonArray(air.values.toList()))
            put("coming_up", Json.parseToJsonElement(upcomingFixture))
            put("maintenance_schedules", JsonArray(reminderSettings.values.toList()))
            put(
                "maintenance_records",
                JsonArray(
                    care.values.map {
                        JsonObject(
                            it + ("attachments" to JsonArray(receipts.values.toList())),
                        )
                    },
                ),
            )
            put(
                "fuel_efficiency",
                obj(
                    efficiencyFixture,
                ),
            )
        }.toString()

    @Before fun setup() {
        if (Build.VERSION.SDK_INT >= 37) {
            shell("pm grant dev.abhishekan.pulse android.permission.ACCESS_LOCAL_NETWORK")
        }
        store = GlobalContext.get().get()
        runBlocking { store.clear() }
        reminderSettings["engine_oil"] =
            obj(
                """{
          "kind":"engine_oil","active_source":"personal",
          "personal":{"kilometers":3000,"duration":4,"unit":"months"},
          "manual":{"kilometers":0,"duration":0,"unit":"months"},"manual_reference":""
        }""",
            )
        reminderSettings["tire_pressure"] =
            obj(
                """{
            "kind":"tire_pressure","active_source":"personal","personal":{"kilometers":0,"duration":1,"unit":"months"},
            "manual":{"kilometers":0,"duration":0,"unit":"months"},"manual_reference":""
        }""",
            )
        reminderSettings["general_service"] =
            obj(
                """{
            "kind":"general_service","active_source":"personal","personal":{"kilometers":5000,"duration":6,"unit":"months"},
            "manual":{"kilometers":0,"duration":0,"unit":"months"},"manual_reference":""
        }""",
            )
        care[10] =
            obj(
                (
                    """{"id":10,""" +
""""category":"service",""" +
""""title":"Annual service",""" +
""""amount":900.50,""" +
""""occurred_at":"2026-10-17T10:00:00Z",""" +
""""odometer_km":1234,""" +
""""provider_name":"Care centre"}"""
                ),
            )
        val config = NetworkConfig("https://garage-fixture.test/api/", false)
        val clock = Clock.systemUTC()
        val cookies = PersistentSessionCookies(store, config, clock)
        client =
            pulseHttpClient(
                config,
                MockEngine { request ->
                    val path = request.url.encodedPath.removePrefix("/api/")
                    if (request.url.host == "receipt-storage.test") {
                        storageCookie = request.headers[HttpHeaders.Cookie]
                        respond(
                            "%PDF-1.4 fixture",
                            HttpStatusCode.OK,
                            headersOf(HttpHeaders.ContentType, "application/pdf"),
                        )
                    } else if (path ==
                        "auth/login"
                    ) {
                        respond(
                            """{"username":"garage-fixture"}""",
                            HttpStatusCode.OK,
                            headersOf(
                                HttpHeaders.ContentType to listOf("application/json"),
                                HttpHeaders.SetCookie to
                                    listOf(
                                        "life_session=garage-test-only; Path=/; Max-Age=3600; Secure; HttpOnly",
                                    ),
                            ),
                        )
                    } else if (path.endsWith("/attachments/3") && request.method == HttpMethod.Get) {
                        respond(
                            "",
                            HttpStatusCode.Found,
                            headersOf(
                                HttpHeaders.Location,
                                "https://receipt-storage.test/signed-receipt",
                            ),
                        )
                    } else {
                        if (offline) throw IOException("Offline fixture")
                        var status = HttpStatusCode.OK
                        val raw = (request.body as? TextContent)?.text ?: "{}"
                        val body =
                            if (request.method == HttpMethod.Get) {
                                when (path) {
                                    "auth/session" -> """{"username":"garage-fixture"}"""
                                    "profile" -> """{"has_profile":true,"name":"Asha","currency":"INR"}"""
                                    "workout/today" -> """{"visited":false}"""
                                    "notifications" -> "[]"
                                    "horizon" ->
                                        """{"currency":"₹","remaining_amount":100,"base_amount":200,"total_deductions":100,"total_transactions":0}"""
                                    "vehicle-catalog/match" -> {
                                        if (catalogOffline) throw IOException("Catalog unavailable")
                                        if (request.url.parameters["make_name"]
                                                .orEmpty()
                                                .trim()
                                                .equals("Honda", true) &&
                                            request.url.parameters["model_name"]
                                                .orEmpty()
                                                .trim()
                                                .equals("Civic", true)
                                        ) {
                                            """{"match":{"id":"car/honda/civic","make_slug":"honda","make_name":"Honda","model_name":"Civic"}}"""
                                        } else {
                                            """{"match":null}"""
                                        }
                                    }
                                    "vehicle-catalog/makes", "vehicle-catalog/models" -> {
                                        if (catalogOffline) throw IOException("Catalog unavailable")
                                        if (request.url.parameters["q"]
                                                .orEmpty()
                                                .startsWith("zz")
                                        ) {
                                            "[]"
                                        } else if (path.endsWith("makes")) {
                                            """[{"id":"honda","name":"Honda"}]"""
                                        } else {
                                            """[{"id":"car/honda/civic","name":"Civic"}]"""
                                        }
                                    }
                                    "vehicles" ->
                                        JsonArray(
                                            vehicles.map { (id, name) ->
                                                buildJsonObject {
                                                    put("id", id)
                                                    put("name", name)
                                                    listOf("catalog_id", "make_name", "model_name").forEach { key ->
                                                        vehicleDetails[id]?.get(key)?.let { put(key, it) }
                                                    }
                                                    put(
                                                        "kind",
                                                        vehicleDetails[id]?.get("kind") ?: JsonPrimitive(existingKind),
                                                    )
                                                    put(
                                                        "fuel_types",
                                                        vehicleDetails[id]?.get("fuel_types") ?: JsonArray(listOf(JsonPrimitive("petrol"))),
                                                    )
                                                }
                                            },
                                        ).toString()
                                    else ->
                                        if (path.endsWith(
                                                "/history",
                                            )
                                        ) {
                                            historyResponseGate?.await()
                                            history(path.split('/')[1].toLong())
                                        } else {
                                            error("Unexpected read $path")
                                        }
                                }
                            } else {
                                mutations++
                                val parts = path.split('/')
                                if (parts.last() == "attachments") {
                                    val wire =
                                        request.body.toByteArray().decodeToString().substringBefore(
                                            "\r\n\r\n",
                                        )
                                    val disposition = wire.lineSequence().first { it.startsWith("Content-Disposition:", true) }
                                    check(disposition.contains("form-data", true))
                                    check(disposition.contains("name=file") || disposition.contains("name=\"file\""))
                                    check(disposition.contains("filename=receipt.pdf") || disposition.contains("filename=\"receipt.pdf\""))
                                    check(!disposition.contains("; file;"))
                                }
                                if (parts.last() == "attachments" &&
                                    storageError
                                ) {
                                    status = HttpStatusCode.InternalServerError
                                } else if (path ==
                                    "vehicles"
                                ) {
                                    val details = obj(raw)
                                    assertTrue(
                                        details.getValue("kind").jsonPrimitive.content in
                                            listOf("car", "motorcycle", "moped", "van", "truck", "bus"),
                                    )
                                    val fuels = details.getValue("fuel_types").jsonArray.map { it.jsonPrimitive.content }
                                    assertTrue(fuels.size in 1..2 && fuels.distinct().size == fuels.size)
                                    val id = next++
                                    vehicles[id] = details.getValue("name").jsonPrimitive.content
                                    vehicleDetails[id] = details
                                } else if (parts.size == 2 && request.method == HttpMethod.Put) {
                                    val id = parts[1].toLong()
                                    val details = obj(raw)
                                    vehicles[id] = details.getValue("name").jsonPrimitive.content
                                    vehicleDetails[id] = details
                                } else if (parts.size == 2 &&
                                    request.method == HttpMethod.Delete
                                ) {
                                    vehicles.remove(parts[1].toLong())
                                    care.clear()
                                    fuel.clear()
                                    air.clear()
                                    receipts.clear()
                                } else {
                                    when (parts[2]) {
                                        "maintenance-schedules" -> {
                                            val key = parts.last()
                                            reminderSettings[key] =
                                                JsonObject(
                                                    obj(raw) +
                                                        mapOf(
                                                            "kind" to JsonPrimitive(key),
                                                        ),
                                                )
                                        }
                                        "tire-pressure" -> pressure = obj(raw)
                                        "air-fills" ->
                                            if (request.method ==
                                                HttpMethod.Delete
                                            ) {
                                                air.remove(parts.last().toLong())
                                            } else {
                                                val id = next++
                                                air[id] =
                                                    JsonObject(
                                                        obj("""{"id":$id,"filled_at":"2026-10-17T10:00:00Z"}""") +
                                                            obj(raw).filterKeys { it == "odometer_km" },
                                                    )
                                            }
                                        "fuel-fillups", "maintenance-records" -> {
                                            val target = if (parts[2] == "fuel-fillups") fuel else care
                                            if (parts.contains("attachments")) {
                                                if (request.method ==
                                                    HttpMethod.Delete
                                                ) {
                                                    receipts.remove(parts.last().toLong())
                                                } else {
                                                    receipts[3] =
                                                        obj(
                                                            (
                                                                """{"id":3,""" +
""""file_name":"receipt.pdf",""" +
""""content_type":"application/pdf",""" +
""""size_bytes":16,""" +
""""created_at":"2026-10-17T10:00:00Z"}"""
                                                            ),
                                                        )
                                                }
                                            } else if (request.method ==
                                                HttpMethod.Delete
                                            ) {
                                                target.remove(parts.last().toLong())
                                            } else {
                                                val id = parts.last().toLongOrNull() ?: next++
                                                val input = obj(raw)
                                                val value =
                                                    buildJsonObject {
                                                        input.forEach { (k, v) -> put(k, v) }
                                                        put("id", id)
                                                        if (parts[2] ==
                                                            "fuel-fillups"
                                                        ) {
                                                            put(
                                                                "items",
                                                                JsonArray(
                                                                    input
                                                                        .getValue(
                                                                            "items",
                                                                        ).jsonArray
                                                                        .map { tank ->
                                                                            JsonObject(
                                                                                tank.jsonObject +
                                                                                    (
                                                                                        "total_cost" to
                                                                                            JsonPrimitive(250.25)
                                                                                    ),
                                                                            )
                                                                        },
                                                                ),
                                                            )
                                                        }
                                                    }
                                                target[id] = value
                                            }
                                        }
                                    }
                                }
                                if (loseSave) {
                                    loseSave = false
                                    offline = true
                                    throw IOException("Lost after commit")
                                }
                                "{}"
                            }
                        respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
                    }
                },
                cookies,
            )
        val api = PulseApi(client)
        val auth = PulseAuthRepository(api, cookies, clock)
        val repo =
            PulseGarageRepository(
                GarageApi(client),
                auth,
                AndroidReceiptFiles(InstrumentationRegistry.getInstrumentation().targetContext),
            )
        overrides =
            module {
                single<AuthRepository> { auth }
                single<DashboardRepository> { PulseDashboardRepository(api, auth) }
                single<ProfileRepository> {
                    PulseProfileRepository(api, auth, PulseDashboardRepository(api, auth))
                }
                single<NotificationsRepository> {
                    PulseNotificationsRepository(api, auth, PulseDashboardRepository(api, auth))
                }
                single<GarageRepository> { repo }
                single<VehicleCatalogRepository> { repo }
            }
        loadKoinModules(overrides)
    }

    @After fun cleanup() {
        monitors.forEach { InstrumentationRegistry.getInstrumentation().removeMonitor(it) }
        scenario?.close()
        unloadKoinModules(overrides)
        loadKoinModules(dataModule)
        client.close()
        runBlocking { store.clear() }
    }

    private fun awaitText(text: String) {
        try {
            compose.waitUntil(15_000) {
                compose.onAllNodesWithText(text).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
            }
        } catch (failure: Throwable) {
            println("Waiting for text: $text")
            println(runCatching { compose.onRoot().printToString(maxDepth = 100) }.getOrElse { "No UI root: ${it.message}" })
            throw failure
        }
    }

    private fun tap(text: String) {
        if (text == "You") {
            compose.openProfileFromNavigation()
            return
        }
        scenario?.onActivity { activity ->
            if (text == "Save" || text.startsWith("Save ")) activity.window.decorView.clearFocus()
        }
        compose.hideAppKeyboard(scenario!!)
        val button = (hasText(text) or hasContentDescription(text)) and hasClickAction() and isEnabled()
        compose.waitUntil(15_000) { compose.onAllNodes(button).fetchSemanticsNodes().isNotEmpty() }
        val node = compose.onAllNodes(button)[0]
        compose.scrollToDisplayed(node)
        node
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
    }

    private fun pick(
        label: String,
        current: String,
        option: String,
    ) {
        tap("$label: $current")
        awaitText(option)
        compose.onNode(hasText(option) and hasAnyAncestor(isPopup())).performScrollTo().performClick()
    }

    private fun closeCatalog(field: String) {
        compose.onNodeWithContentDescription("Close sheet").performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.waitUntil(15_000) { compose.onAllNodes(hasTestTag("garage-catalog-$field")).fetchSemanticsNodes().isEmpty() }
    }

    private fun chooseCatalog(
        field: String,
        option: String,
    ) {
        val row = hasText(option) and hasClickAction() and !hasSetTextAction() and hasAnyAncestor(hasTestTag("garage-catalog-$field"))
        compose.waitUntil(15_000) { compose.onAllNodes(row).fetchSemanticsNodes().size == 1 }
        compose.onNode(row).performClick()
        compose.waitUntil(15_000) { compose.onAllNodes(hasTestTag("garage-catalog-$field")).fetchSemanticsNodes().isEmpty() }
    }

    private fun chooseSecondVehicleFuel(fuel: String) {
        compose
            .onNode(hasText(fuel) and hasClickAction() and hasAnyAncestor(hasTestTag("vehicle-secondary-fuel")))
            .performScrollTo()
            .performClick()
    }

    private fun field(
        label: String,
        value: String,
    ) {
        val field = (hasText(label) or hasContentDescription(label)) and hasSetTextAction()
        compose.waitUntil(15_000) { compose.onAllNodes(field).fetchSemanticsNodes().isNotEmpty() }
        val node = compose.onNode(field)
        if (hasAnyAncestor(hasScrollAction()).matches(node.fetchSemanticsNode())) node.performScrollTo()
        node.performTextReplacement(value)
    }

    private fun confirm(text: String) {
        val matcher = hasText(text) and hasAnyAncestor(isDialog())
        try {
            compose.waitUntil(15_000) {
                compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (
            error: Exception,
        ) {
            screenshot("confirmation-failure")
            throw error
        }
        compose.onNode(matcher).performClick()
    }

    private fun launchGarage() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitText("Welcome back")
        field("Username", "garage-fixture")
        field("Password", "test-only")
        tap("Continue")
        awaitText("Asha")
        tap("Garage")
        awaitText("Your garage")
    }

    private fun select() {
        tap("View Comet")
        awaitText("Care, at a glance")
    }

    private fun action(
        tag: String,
        action: String,
    ) {
        compose
            .onNode(
                hasText(action) and hasAnyAncestor(hasTestTag(tag)),
            ).performScrollTo()
            .assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.OnClick) { it() }
    }

    private fun shell(command: String) =
        ParcelFileDescriptor
            .AutoCloseInputStream(
                InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command),
            ).use {
                String(it.readBytes()).trim()
            }

    private fun screenshot(
        name: String,
        dialog: Boolean = false,
    ) {
        compose.waitForIdle()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.externalCacheDir, "pulse-phase5-$name.png")
        val bitmap =
            if (dialog) {
                compose
                    .onNode(
                        isDialog(),
                    ).captureToImage()
                    .asAndroidBitmap()
            } else {
                checkNotNull(
                    InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot(),
                )
            }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        shell("cp ${file.absolutePath} /sdcard/Download/${file.name}")
    }

    private fun resultMonitor(
        action: String,
        result: Intent? = null,
        success: Boolean = true,
    ): Instrumentation.ActivityMonitor =
        Instrumentation
            .ActivityMonitor(
                IntentFilter(action).apply {
                    if (action in
                        listOf(Intent.ACTION_OPEN_DOCUMENT, Intent.ACTION_CREATE_DOCUMENT)
                    ) {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        addDataType("*/*")
                    }
                },
                Instrumentation.ActivityResult(
                    if (success) Activity.RESULT_OK else Activity.RESULT_CANCELED,
                    result,
                ),
                true,
            ).also {
                monitors += it
                InstrumentationRegistry.getInstrumentation().addMonitor(it)
            }

    @Test fun vehicleTabsStayBelowTheAppBar() {
        launchGarage()
        select()
        val bar = compose.onNode(hasTestTag("pulse-top-app-bar"))
        bar.assertIsDisplayed()
        val barBounds = bar.getUnclippedBoundsInRoot()
        for (title in listOf("Overview", "Fuel", "Maintenance", "Tires & air")) {
            val tab = compose.onNode(hasText(title) and isSelectable())
            tab.performScrollTo().assertIsDisplayed()
            assertTrue(tab.getUnclippedBoundsInRoot().top >= barBounds.bottom)
        }
        tap("Fuel")
        compose.onNode(hasText("Fuel") and isSelectable()).assertIsSelected()
        compose.onNode(hasTestTag("pulse-top-app-bar") and hasAnyDescendant(hasText("Comet"))).assertIsDisplayed()
    }

    @Test fun vehicleDetailSwipesSelectAdjacentTabs() {
        launchGarage()
        select()
        val overviewBody = vehicleTabBody("Care, at a glance")
        overviewBody.performTouchInput { swipeRight() }
        compose.onNode(hasText("Overview") and isSelectable()).assertIsSelected()

        overviewBody.performTouchInput { swipeLeft() }
        awaitText("Fuel history")
        compose.onNode(hasText("Fuel") and isSelectable()).assertIsSelected()

        vehicleTabBody("Fuel history").performTouchInput { swipeRight() }
        awaitText("Care, at a glance")
        compose.onNode(hasText("Overview") and isSelectable()).assertIsSelected()
    }

    @Test fun vehicleWizardAppBarBackMatchesSystemBack() {
        launchGarage()
        compose.onNode(hasTestTag("pulse-top-app-bar")).assertDoesNotExist()
        tap("Add vehicle")
        compose.onNode(hasTestTag("pulse-top-app-bar") and hasAnyDescendant(hasText("Add vehicle"))).assertIsDisplayed()
        tap("Enter manually")
        field("Vehicle name", "Draft scooter")
        tap("Motorcycle")
        tap("Next")
        compose.onNode(hasContentDescription("Back to garage")).assertIsDisplayed().performClick()
        awaitText("Which vehicle?")
        compose.onNode(hasText("Draft scooter") and hasSetTextAction()).assertExists()
        compose.onNode(hasContentDescription("Back to garage")).performClick()
        confirm("Discard edits")
        compose.onNode(hasTestTag("pulse-top-app-bar")).assertDoesNotExist()
        assertEquals(0, mutations)
    }

    @Test fun collectionArtworkAndLongNamesKeepVehicleActionsAccessible() {
        vehicles[2] = "Weekend adventure motorcycle with a long name"
        launchGarage()
        compose.onNodeWithText("Add vehicle").assertIsDisplayed()
        compose.onNodeWithText("View Comet").performScrollTo().assertIsDisplayed()
        screenshot("redesigned-collection")
        compose
            .onNodeWithText("View Weekend adventure motorcycle with a long name")
            .performScrollTo()
            .assertIsDisplayed()
        select()
        compose.onNodeWithText("Care, at a glance").performScrollTo().assertIsDisplayed()
    }

    @Test fun collectionUsesTwoColumnsOnTabletAndOneOnPhone() {
        val size = shell("wm size").lineSequence().firstOrNull { it.startsWith("Override size:") }?.substringAfter(": ")
        val density = shell("wm density").lineSequence().firstOrNull { it.startsWith("Override density:") }?.substringAfter(": ")
        val fontScale = shell("settings get system font_scale").toFloatOrNull() ?: 1f
        try {
            shell("wm density 320")
            shell("wm size 786x1700")
            shell("settings put system font_scale 1.0")
            vehicles[2] = "Second vehicle"
            launchGarage()
            awaitText("View Second vehicle")
            val first = compose.onNodeWithText("View Comet")
            val second = compose.onNodeWithText("View Second vehicle")
            assertTrue(second.getUnclippedBoundsInRoot().top > first.getUnclippedBoundsInRoot().top)

            shell("wm size 1280x1800")
            compose.waitUntil(15_000) {
                val a = first.getUnclippedBoundsInRoot()
                val b = second.getUnclippedBoundsInRoot()
                b.left > a.left && b.top == a.top
            }
        } finally {
            shell("wm size ${size ?: "reset"}")
            shell("wm density ${density ?: "reset"}")
            shell("settings put system font_scale $fontScale")
        }
    }

    @Test fun vehicleDetailsKeepTabOnRecreationAndStartOnOverviewForEachNewEntry() {
        vehicles[2] = "Second vehicle"
        launchGarage()
        select()
        compose.onNodeWithText("Your garage").assertDoesNotExist()
        compose.onNodeWithText("Add vehicle").assertDoesNotExist()
        compose.onNodeWithContentDescription("Back to Garage").assertIsDisplayed()
        tap("Maintenance")

        scenario!!.recreate()
        awaitText("Add maintenance")
        compose.onNodeWithContentDescription("Back to Garage").assertIsDisplayed().performClick()
        awaitText("Your garage")

        tap("View Second vehicle")
        awaitText("Care, at a glance")
        tap("Fuel")
        awaitText("Fuel history")
        scenario!!.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        awaitText("Your garage")

        tap("View Second vehicle")
        awaitText("Care, at a glance")
    }

    @Test fun pullToRefreshLoadsUpdatedVehicleHistory() {
        launchGarage()
        select()
        compose.onNodeWithText("Refresh vehicle history").assertDoesNotExist()
        val gate = CompletableDeferred<Unit>()
        try {
            compose.runOnIdle {
                historyResponseGate = gate
                vehicles[1] = "Updated Comet"
            }
            vehicleTabBody("Care, at a glance").performTouchInput { swipeDown() }
            compose.onNode(hasTestTag("garage-history-refreshing")).assertIsDisplayed()
            compose.onNodeWithText("Comet").assertIsDisplayed()
            compose.onNodeWithText("Care, at a glance").assertExists()
            compose.onNodeWithText("Loading your garage").assertDoesNotExist()
        } finally {
            historyResponseGate = null
            gate.complete(Unit)
        }
        awaitText("Updated Comet")
        compose.onNode(hasTestTag("garage-history-refreshing")).assertDoesNotExist()
        tap("Fuel")
        compose.runOnIdle { vehicles[1] = "Refreshed Comet" }
        vehicleTabBody("Fuel history").performTouchInput { swipeDown() }
        awaitText("Refreshed Comet")
    }

    private fun vehicleTabBody(heading: String) =
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange) and hasAnyDescendant(hasText(heading)))

    @Test fun fuelCardsCalculateTotalAndKeepOptionalDetailsAcrossRecreation() {
        launchGarage()
        select()
        tap("Fuel")
        tap("Add fuel fill-up")
        screenshot("fuel-cards-trip")
        val saveButton = compose.onNodeWithText("Save")
        val cancelButton = compose.onNodeWithText("Cancel")
        val saveBounds = saveButton.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val cancelBounds = cancelButton.assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertEquals(cancelBounds.top, saveBounds.top, 1f)
        assertEquals(cancelBounds.width, saveBounds.width, 1f)
        assertTrue(cancelBounds.right < saveBounds.left)
        compose.onNodeWithText("Trip details").assertIsDisplayed()
        compose.onAllNodesWithText("Remove second tank").assertCountEquals(0)
        compose
            .onNode((hasText("Notes (optional)") or hasContentDescription("Notes (optional)")) and hasSetTextAction())
            .performScrollTo()
        assertEquals(saveBounds, saveButton.assertIsDisplayed().fetchSemanticsNode().boundsInRoot)
        assertEquals(cancelBounds, cancelButton.assertIsDisplayed().fetchSemanticsNode().boundsInRoot)
        field("Odometer (km)", "1500")
        field("Quantity (L) · tank 1", "2.5")
        field("Price per litre (₹) · tank 1", "100")
        val total = compose.onNodeWithContentDescription("Total cost (₹) · tank 1")
        assertEquals("250", total.fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
        compose.onNodeWithContentDescription("Price per litre (₹) · tank 1").performScrollTo().performClick()
        compose.onNodeWithText("Save").assertIsDisplayed()
        compose.onNodeWithText("Cancel").assertIsDisplayed()
        screenshot("fuel-cards-keyboard")
        scenario?.onActivity { activity ->
            activity
                .getSystemService(InputMethodManager::class.java)
                .hideSoftInputFromWindow(activity.window.decorView.windowToken, 0)
        }
        tap("Partial")
        tap("How does this affect efficiency?")
        compose
            .onNode(hasText("A partial fill counts toward the next full-to-full efficiency interval.") and hasAnyAncestor(isDialog()))
            .assertIsDisplayed()
        confirm("OK")
        tap("Missed fill-up")
        tap("How does this affect efficiency?")
        compose
            .onNode(
                hasText("A missed fill resets the efficiency baseline. The next full tank starts a new interval.") and
                    hasAnyAncestor(isDialog()),
            ).assertIsDisplayed()
        confirm("OK")
        tap("Full")
        tap("Add second fuel tank")
        field("Quantity (L) · tank 2", "1")
        tap("Remove second tank")
        tap("Add second fuel tank")
        assertEquals(
            "1",
            compose
                .onNodeWithContentDescription(
                    "Quantity (L) · tank 2",
                ).fetchSemanticsNode()
                .config[SemanticsProperties.EditableText]
                .text,
        )
        tap("Remove second tank")
        field("Notes (optional)", "Evening pit stop")
        screenshot("fuel-cards-before-recreation")
        scenario?.recreate()
        screenshot("fuel-cards-after-recreation")
        awaitText("Save")
        compose.onNodeWithText("Evening pit stop").performScrollTo().assertIsDisplayed()
        screenshot("fuel-cards-notes")
        tap("Save")
        awaitText("1500")
        assertEquals(
            "Evening pit stop",
            fuel.values
                .single()["notes"]
                ?.jsonPrimitive
                ?.content,
        )
    }

    @Test fun tabletVehicleArtworkCyclesUntilTypeSelectedWithoutChangingDraft() {
        val originalSize =
            shell("wm size")
                .lineSequence()
                .firstOrNull { it.startsWith("Override size:") }
                ?.substringAfter(": ")
        val originalDensity =
            shell("wm density")
                .lineSequence()
                .firstOrNull { it.startsWith("Override density:") }
                ?.substringAfter(": ")
        val originalAnimationScale = shell("settings get global animator_duration_scale").toFloatOrNull() ?: 1f
        val originalFontScale = shell("settings get system font_scale").toFloatOrNull() ?: 1f
        try {
            launchGarage()
            // CI starts a phone with animations disabled; this case exercises the tablet animation.
            shell("wm size 2560x1800")
            shell("wm density 320")
            shell("settings put system font_scale 1.0")
            shell("settings put global animator_duration_scale 1")
            compose.waitUntil(15_000) {
                val configuration =
                    InstrumentationRegistry
                        .getInstrumentation()
                        .targetContext.resources.configuration
                configuration.densityDpi == 320 &&
                    configuration.fontScale == 1f &&
                    usesNavigationRail() &&
                    ValueAnimator.areAnimatorsEnabled()
            }
            awaitText("Your garage")
            tap("Add vehicle")
            tap("Enter manually")
            field("Vehicle name", "Unsaved scooter")
            compose.onNodeWithText("Add vehicle").assertIsDisplayed()
            val artwork = hasTestTag("vehicle-editor-artwork")
            compose.onNode(artwork).assertExists()
            val first = compose.onNode(artwork).captureToImage().asAndroidBitmap()
            try {
                compose.mainClock.advanceTimeBy(10_500)
                compose.waitUntil(12_000) {
                    val next = compose.onNode(artwork).captureToImage().asAndroidBitmap()
                    val changed = !first.sameAs(next)
                    next.recycle()
                    changed
                }
            } finally {
                first.recycle()
            }
            tap("Motorcycle")
            compose.onNodeWithText("Add vehicle").assertIsDisplayed()
            compose.mainClock.advanceTimeBy(2_500)
            compose.waitForIdle()
            val motorcycle = compose.onNode(artwork).captureToImage().asAndroidBitmap()
            try {
                compose.mainClock.advanceTimeBy(10_500)
                val selected = compose.onNode(artwork).captureToImage().asAndroidBitmap()
                assertTrue("Selected vehicle artwork should stay fixed", motorcycle.sameAs(selected))
                selected.recycle()
                tap("Car")
                compose.onNodeWithText("Add vehicle").assertIsDisplayed()
                compose.mainClock.advanceTimeBy(2_500)
                val car = compose.onNode(artwork).captureToImage().asAndroidBitmap()
                assertTrue("Selecting a different vehicle type should change its artwork", !motorcycle.sameAs(car))
                car.recycle()
            } finally {
                motorcycle.recycle()
            }
            compose.onNode(hasText("Unsaved scooter") and hasSetTextAction()).assertExists()
            assertEquals(0, mutations)
            screenshot("vehicle-artwork-cycle")
        } finally {
            scenario?.close()
            scenario = null
            shell("settings put global animator_duration_scale $originalAnimationScale")
            shell("settings put system font_scale $originalFontScale")
            shell("wm size ${originalSize ?: "reset"}")
            shell("wm density ${originalDensity ?: "reset"}")
        }
    }

    @Test fun addVehicleCancelAndBackKeepDiscardProtection() {
        launchGarage()
        tap("Add vehicle")
        tap("Enter manually")
        field("Vehicle name", "Unsaved scooter")
        compose.onNodeWithText("Cancel").assertIsDisplayed().performClick()
        confirm("Discard edits")
        awaitText("Add vehicle")
        tap("Add vehicle")
        tap("Enter manually")
        field("Vehicle name", "Back button draft")
        tap("Motorcycle")
        tap("Next")
        compose.onNode(hasContentDescription("Back to garage")).assertIsDisplayed().performClick()
        confirm("Discard edits")
        awaitText("Add vehicle")
        tap("Add vehicle")
        compose.onNode(hasContentDescription("Back to garage")).assertIsDisplayed().performClick()
        awaitText("Add vehicle")
        assertEquals(0, mutations)
    }

    @Test fun addVehiclePreservesOptionalPressures() {
        launchGarage()
        tap("Add vehicle")
        compose.onNodeWithText("Add a new vehicle").assertDoesNotExist()
        tap("Enter manually")
        field("Vehicle name", "City scooter")
        tap("Motorcycle")
        tap("Next")
        tap("Electric")
        compose.onNodeWithText("Cancel").assertDoesNotExist()
        compose.onNodeWithText("Back").assertIsDisplayed()
        tap("Next")
        compose.onNodeWithText("Tyre pressure").performScrollTo()
        screenshot("add-vehicle-top")
        field("Front · solo (PSI)", "28.5")
        field("Rear · solo (PSI)", "32")
        field("Front · pillion (PSI)", "30")
        field("Rear · pillion (PSI)", "36")
        compose.onNodeWithText("Active vehicle").assertDoesNotExist()
        compose.onNodeWithText("Cancel").assertDoesNotExist()
        scenario!!.recreate()
        awaitText("Tyre pressure")
        compose.onNodeWithText("Save").assertIsDisplayed()
        screenshot("add-vehicle-pressures")
        tap("Save")
        compose.waitUntil(15_000) { vehicleDetails.values.any { it["name"]?.jsonPrimitive?.content == "City scooter" } }
        awaitText("City scooter")
        val saved = vehicleDetails.values.single()
        assertEquals("true", saved.getValue("is_active").jsonPrimitive.content)
        assertEquals("28.5", saved.getValue("front_tire_pressure_solo").jsonPrimitive.content)
        assertEquals("32", saved.getValue("rear_tire_pressure_solo").jsonPrimitive.content)
        assertEquals("30", saved.getValue("front_tire_pressure_pillion").jsonPrimitive.content)
        assertEquals("36", saved.getValue("rear_tire_pressure_pillion").jsonPrimitive.content)
        assertEquals(listOf("electric"), saved.getValue("fuel_types").jsonArray.map { it.jsonPrimitive.content })
    }

    @Test fun catalogVehicleSelectionSurvivesRecreationAndCanBeEdited() {
        launchGarage()
        tap("Add vehicle")
        tap("Car")
        compose.onInput("Search makes").assertDoesNotExist()
        tap("Make: Select an option")
        awaitText("Honda")
        compose.onInput("Search makes").performClick()
        field("Search makes", "Honda")
        chooseCatalog("make", "Honda")
        compose.onInput("Search makes").assertDoesNotExist()
        tap("Model: Select an option")
        field("Search models", "Civic")
        scenario!!.recreate()
        compose.awaitInput("Search models")
        chooseCatalog("model", "Civic")
        field("Vehicle name", "Weekend Civic")
        scenario!!.recreate()
        awaitText("Weekend Civic")
        tap("Model: Civic")
        compose.awaitInput("Search models")
        screenshot("vehicle-catalog-picker")
        closeCatalog("model")
        tap("Next")
        tap("Petrol")
        tap("Next")
        tap("Save")
        awaitText("View Weekend Civic")
        tap("View Weekend Civic")
        tap("Edit vehicle")
        compose.waitUntil(15_000) { compose.onAllNodes(hasText("Weekend Civic") and hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("Back to Garage").assertDoesNotExist()
        compose.onNode(hasText("Weekend Civic") and hasSetTextAction()).performScrollTo().assertIsDisplayed()
        field("Vehicle name", "Daily Civic")
        tap("Next")
        tap("Next")
        tap("Save")
        awaitText("Daily Civic")
        val saved = vehicleDetails.values.single()
        assertEquals("car/honda/civic", saved.getValue("catalog_id").jsonPrimitive.content)
        assertEquals("Honda", saved.getValue("make_name").jsonPrimitive.content)
        assertEquals("Civic", saved.getValue("model_name").jsonPrimitive.content)
        compose.onNodeWithContentDescription("Edit vehicle").performScrollTo()
        screenshot("vehicle-catalog-details")
    }

    @Test fun catalogSheetsKeepSearchAndSelectionAccessibleOnTabletLayout() {
        val originalSize = shell("wm size").lineSequence().firstOrNull { it.startsWith("Override size:") }?.substringAfter(": ")
        val originalDensity = shell("wm density").lineSequence().firstOrNull { it.startsWith("Override density:") }?.substringAfter(": ")
        try {
            shell("wm size 2560x1800")
            shell("wm density 320")
            catalogVehicleSelectionSurvivesRecreationAndCanBeEdited()
        } finally {
            shell(originalSize?.let { "wm size $it" } ?: "wm size reset")
            shell(originalDensity?.let { "wm density $it" } ?: "wm density reset")
        }
    }

    @Test fun catalogFailureRetryAndNoResultsKeepManualEntryAvailable() {
        catalogOffline = true
        launchGarage()
        tap("Add vehicle")
        tap("Car")
        tap("Make: Select an option")
        awaitText("Try again")
        catalogOffline = false
        tap("Try again")
        chooseCatalog("make", "Honda")
        tap("Motorcycle")
        compose.onNodeWithContentDescription("Make: Select an option").assertExists()
        compose.onNodeWithText("Model: Civic").assertDoesNotExist()
        tap("Make: Select an option")
        field("Search makes", "zz-missing")
        awaitText("No matches. Try another search or enter your vehicle manually.")
        closeCatalog("make")
        tap("Enter manually")
        tap("Bus")
        field("Make (optional)", "Local")
        field("Model (optional)", "City bus")
        field("Vehicle name", "Our bus")
        tap("Next")
        tap("Diesel")
        tap("Next")
        tap("Save")
        awaitText("View Our bus")
        val saved = vehicleDetails.values.single()
        assertEquals("bus", saved.getValue("kind").jsonPrimitive.content)
        assertEquals("", saved.getValue("catalog_id").jsonPrimitive.content)
    }

    @Test fun catalogSheetsDismissWithoutSelectingAndKeepSearchWhenReopened() {
        launchGarage()
        tap("Add vehicle")
        tap("Car")
        tap("Make: Select an option")
        field("Search makes", "zz-missing")
        awaitText("No matches. Try another search or enter your vehicle manually.")
        closeCatalog("make")
        compose.onNodeWithContentDescription("Make: Select an option").assertExists()
        compose.onInput("Search makes").assertDoesNotExist()
        tap("Make: Select an option")
        awaitText("zz-missing")
        field("Search makes", "Honda")
        compose.waitUntil(15_000) {
            compose
                .onAllNodes(
                    hasText("Honda") and hasClickAction() and hasAnyAncestor(hasTestTag("garage-catalog-make")),
                ).fetchSemanticsNodes()
                .isNotEmpty()
        }
        chooseCatalog("make", "Honda")
        tap("Model: Select an option")
        field("Search models", "Civic")
        closeCatalog("model")
        compose.onNodeWithContentDescription("Model: Select an option").assertExists()
        assertEquals(0, mutations)
    }

    @Test fun existingUnclassifiedVehicleCanBeClassifiedWithoutLosingItsName() {
        existingKind = "unknown"
        launchGarage()
        select()
        awaitText("Kind not selected")
        tap("Edit vehicle")
        tap("Van")
        field("Make (optional)", "Custom")
        field("Model (optional)", "Courier")
        tap("Next")
        tap("Next")
        tap("Save")
        compose.waitUntil(15_000) { compose.onAllNodes(hasContentDescription("Edit vehicle")).fetchSemanticsNodes().isNotEmpty() }
        assertEquals("Comet", vehicles[1])
        assertEquals(
            "van",
            vehicleDetails
                .getValue(1)
                .getValue("kind")
                .jsonPrimitive.content,
        )
    }

    @Test fun vehicleClassificationRequiresSelectionsAndSurvivesRecreation() {
        launchGarage()
        tap("Add vehicle")
        tap("Enter manually")
        field("Vehicle name", "Dual fuel car")
        compose.onNodeWithText("Next").assertIsNotEnabled()
        tap("Car")
        tap("Next")
        compose.onNodeWithText("Next").assertIsNotEnabled()
        tap("Petrol")
        tap("Dual tank (two fuel types)")
        compose.onNodeWithText("Next").assertIsNotEnabled()
        chooseSecondVehicleFuel("CNG")
        scenario!!.recreate()
        awaitText("What powers it?")
        screenshot("vehicle-classification")
        tap("Next")
        tap("Back")
        awaitText("What powers it?")
        tap("Next")
        tap("Save")
        awaitText("Dual fuel car")
        awaitText("Car · Petrol + CNG")
        assertEquals(1, mutations)
    }

    @Test fun manualMatchRequiresExplicitAcceptanceAndKeepsNickname() {
        launchGarage()
        tap("Add vehicle")
        tap("Enter manually")
        tap("Car")
        field("Make (optional)", "Honda")
        field("Model (optional)", "Civic")
        field("Vehicle name", "My Civic")
        awaitText("Use match")
        assertEquals(0, mutations)
        screenshot("vehicle-manual-match")
        tap("Use match")
        compose.onNodeWithContentDescription("Make: Honda").assertExists()
        field("Vehicle name", "My Civic")
        tap("Next")
        tap("Petrol")
        tap("Next")
        screenshot("vehicle-review")
        tap("Save")
        awaitText("View My Civic")
        assertEquals(
            "car/honda/civic",
            vehicleDetails.values
                .single()
                .getValue("catalog_id")
                .jsonPrimitive.content,
        )
    }

    @Test fun overviewShowsZeroEfficiencyBeforeFirstFillUp() {
        efficiencyFixture = "{}"
        launchGarage()
        select()
        compose.onNodeWithText("Petrol · your efficiency").assertExists()
        compose.onNodeWithText("km/L").assertExists()
        assertTrue(compose.onAllNodesWithText("0").fetchSemanticsNodes().size >= 4)
        compose.onNodeWithText("Your story starts here").assertDoesNotExist()
        compose.onNodeWithText("Not enough history").assertDoesNotExist()
    }

    @Test fun reminderCancelKeepsSavedIntervals() {
        val initial = reminderSettings.getValue("engine_oil")
        reminderSettings["engine_oil"] =
            JsonObject(
                initial +
                    mapOf(
                        "active_source" to JsonPrimitive("manual"),
                        "manual" to obj("""{"kilometers":5000,"duration":6,"unit":"months"}"""),
                    ),
            )
        launchGarage()
        select()
        tap("Maintenance")
        compose.onNode(hasTestTag("maintenance-reminders")).performScrollTo().performClick()
        compose.onNode(hasTestTag("reminder-task-engine_oil")).performScrollTo().performClick()
        compose.onNode(hasTestTag("schedule-engine_oil-manual-km")).performScrollTo().performTextReplacement("8000")
        tap("Cancel")
        compose.onNode(hasTestTag("reminder-task-engine_oil")).performScrollTo().performClick()
        compose.onNode(hasTestTag("schedule-engine_oil-manual-km")).performScrollTo()
        compose.onNodeWithText("5000").assertExists()
        assertEquals(
            "5000",
            reminderSettings
                .getValue("engine_oil")
                .getValue("manual")
                .jsonObject
                .getValue("kilometers")
                .jsonPrimitive.content,
        )
    }

    @Test fun reminderSettingsKeepBothSourcesAndActiveChoice() {
        launchGarage()
        select()
        compose.onNode(hasTestTag("maintenance-reminders")).assertDoesNotExist()
        tap("Maintenance")
        compose.onNode(hasTestTag("maintenance-reminders")).performScrollTo().performClick()
        compose.onNode(hasTestTag("reminder-task-tire_pressure")).performScrollTo().performClick()
        awaitText("Tire pressure reminder")
        tap("Back to reminder settings")
        compose.onNode(hasTestTag("reminder-task-general_service")).performScrollTo().performClick()
        awaitText("General service reminder")
        tap("Back to reminder settings")
        compose.onNode(hasTestTag("reminder-task-engine_oil")).performScrollTo().performClick()
        awaitText("Engine oil reminder")
        compose.onNodeWithText("App default").assertDoesNotExist()
        compose.onNodeWithText("Time unit").assertDoesNotExist()
        screenshot("reminder-redesign-top")

        fun interval(
            tag: String,
            value: String,
        ) {
            compose.onNode(hasTestTag("schedule-engine_oil-$tag")).performScrollTo().performTextReplacement(value)
        }
        interval("personal-km", "3000")
        interval("personal-time", "4")
        interval("manual-km", "5000")
        interval("manual-time", "6")
        field("Manual reference or page (optional)", "Page 42")
        compose.onNode(hasTestTag("schedule-source-manual")).performScrollTo().performClick()
        scenario?.recreate()
        compose.onNode(hasTestTag("schedule-engine_oil-manual-km")).performScrollTo()
        compose.onNodeWithText("5000").assertExists()
        screenshot("reminder-engine-oil")
        compose.onNode(hasTestTag("schedule-save-engine_oil")).performClick()
        compose.waitUntil(10000) { reminderSettings["engine_oil"]?.get("active_source")?.jsonPrimitive?.content == "manual" }
        val setting = reminderSettings.getValue("engine_oil")
        assertEquals(
            "3000",
            setting
                .getValue("personal")
                .jsonObject
                .getValue("kilometers")
                .jsonPrimitive.content,
        )
        assertEquals(
            "5000",
            setting
                .getValue("manual")
                .jsonObject
                .getValue("kilometers")
                .jsonPrimitive.content,
        )
        assertEquals("Page 42", setting.getValue("manual_reference").jsonPrimitive.content)
        assertEquals(
            "months",
            setting
                .getValue("personal")
                .jsonObject
                .getValue("unit")
                .jsonPrimitive.content,
        )
        assertEquals(
            "months",
            setting
                .getValue("manual")
                .jsonObject
                .getValue("unit")
                .jsonPrimitive.content,
        )
        tap("Back to reminder settings")
        tap("Back to Maintenance")
        compose.onNodeWithText("Add maintenance").assertExists()
        tap("Overview")
        compose.onNodeWithText("Coming up").performScrollTo().assertIsDisplayed()
        compose.onNode(hasTestTag("maintenance-reminders")).assertDoesNotExist()
    }

    @Test fun redesignedOverviewShowsUpcomingAndNavigatesToPressure() {
        upcomingFixture = """[
          {"kind":"engine_oil","status":"upcoming","due_date":"2027-01-07","remaining_days":66,"remaining_km":640,"progress":0.8},
          {"kind":"tire_pressure","status":"overdue","remaining_days":-4,"last_at":"2026-10-15T10:00:00Z"},
          {"kind":"general_service","status":"no_history"}
        ]"""
        efficiencyFixture =
            """{"petrol":{"total_cost":2000,"total_volume":20,"average_km_per_litre":22.1,"last_km_per_litre":22.1,"min_km_per_litre":22.1,"max_km_per_litre":22.1}}"""
        pressure =
            obj(
                """{"front_tire_pressure_solo":27,"rear_tire_pressure_solo":34,"front_tire_pressure_pillion":29,"rear_tire_pressure_pillion":36}""",
            )
        launchGarage()
        select()
        compose.onNodeWithText("Latest care").assertDoesNotExist()
        compose.onNodeWithText("Air fills are recorded at the server’s current time.").assertDoesNotExist()
        compose.onAllNodesWithText("Comet").assertCountEquals(1)
        compose.onNodeWithText("Comet").assertIsDisplayed()
        compose.onNodeWithContentDescription("Back to Garage").assertIsDisplayed()
        val titleBounds = compose.onNodeWithText("Comet").getUnclippedBoundsInRoot()
        val backBounds = compose.onNodeWithContentDescription("Back to Garage").getUnclippedBoundsInRoot()
        assertTrue(titleBounds.left >= backBounds.right)
        assertTrue(titleBounds.top < backBounds.bottom)
        compose.onAllNodesWithText("22.1").assertCountEquals(4)
        compose.onNodeWithText("km/L").assertExists()
        screenshot("detail-redesign-top")
        compose.onNodeWithText("Coming up").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Set pressure").assertDoesNotExist()
        compose.onNodeWithText("Oil change").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Service check").performScrollTo().assertIsDisplayed()
        screenshot("detail-coming-up")
        tap("Check tire pressure")
        awaitText("Record air fill")
        compose.onNodeWithText("Record air fill").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Solo").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Pillion").performScrollTo().assertIsDisplayed()
        screenshot("detail-redesign-pressure")
        tap("Set pressure")
        awaitText("Save")
    }

    @Test fun redesignedTiresAirKeepsPressureHistoryAndActionsAccessible() {
        pressure =
            obj(
                """{"front_tire_pressure_solo":27,"rear_tire_pressure_solo":34,"front_tire_pressure_pillion":29,"rear_tire_pressure_pillion":36}""",
            )
        air[41] = obj("""{"id":41,"filled_at":"2026-09-27T17:47:00Z"}""")
        launchGarage()
        select()
        tap("Tires & air")
        compose.onNodeWithText("Solo").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("27").assertExists()
        compose.onNodeWithText("34").assertExists()
        compose.onNodeWithText("Pillion").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("29").assertExists()
        compose.onNodeWithText("36").assertExists()
        compose.onNodeWithText("Air fill 41").performScrollTo().assertIsDisplayed()
        screenshot("tires-air-history")
        tap("Delete air fill 41")
        confirm("Delete")
        compose.waitUntil(10_000) { air.isEmpty() }
        compose.onNodeWithText("No air fills recorded").performScrollTo().assertIsDisplayed()
        tap("Record air fill")
        awaitText("Record air fill?")
        assertTrue(air.isEmpty())
        confirm("Cancel")
        assertTrue(air.isEmpty())
        tap("Record air fill")
        confirm("Record")
        compose.waitUntil(10_000) { air.size == 1 }
        tap("Set pressure")
        awaitText("Save")
    }

    @Test fun redesignedFuelHistoryKeepsBadgesAndActionsAccessible() {
        fuel[41] =
            obj(
                """{"id":41,"odometer_km":34820,"filled_at":"2026-10-04T01:53:00Z","items":[{"fuel_type":"petrol","fill_type":"full","quantity":10,"unit_price":100,"total_cost":1000}]}""",
            )
        launchGarage()
        select()
        tap("Fuel")
        awaitText("34820")
        compose.onNodeWithText("Petrol").assertExists()
        compose.onNodeWithText("Full").assertExists()
        compose.onNodeWithText("10 L").assertExists()
        screenshot("fuel-redesign")
        action("garage-fuel-41", "Edit")
        awaitText("Save")
        tap("Cancel")
        action("garage-fuel-41", "Delete")
        confirm("Delete")
        awaitText("No fuel fill-ups")
        assertTrue(fuel.isEmpty())
    }

    @Test fun maintenancePickersPreserveDraftAndSaveSelection() {
        launchGarage()
        select()
        tap("Maintenance")
        tap("Add maintenance")
        field("Title", "Brake service")
        field("Amount (₹)", "1250")
        compose.onNode(hasTestTag("maintenance-add-work")).performScrollTo().performClick()
        compose.waitUntil(5_000) { compose.onAllNodes(hasTestTag("maintenance-work-editor")).fetchSemanticsNodes().isNotEmpty() }
        screenshot("maintenance-work-page")
        compose.onNode(hasTestTag("maintenance-work-save")).performClick()
        compose.waitUntil(5_000) { compose.onAllNodes(hasTestTag("maintenance-work-0")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(hasTestTag("maintenance-category")).performScrollTo().performClick()
        awaitText("Choose maintenance category")
        screenshot("maintenance-category-sheet")
        compose.onNode(hasTestTag("maintenance-category-repair")).performClick()
        compose.onNode(hasTestTag("maintenance-category")).assertExists()
        compose.onNode(hasTestTag("maintenance-category")).performClick()
        compose.onNodeWithContentDescription("Close sheet").performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.onNode(hasTestTag("maintenance-date")).performScrollTo().performClick()
        awaitText("Choose date")
        screenshot("maintenance-date-sheet")
        tap("Close")
        compose.onNode(hasTestTag("maintenance-time")).performScrollTo().performClick()
        awaitText("Choose time")
        confirm("Cancel")
        scenario?.recreate()
        compose.onNode(hasContentDescription("Title") and hasSetTextAction()).assertExists()
        compose.onNode(hasTestTag("maintenance-category")).performScrollTo()
        compose.onNode(hasTestTag("maintenance-category")).assertExists()
        screenshot("maintenance-form")
        tap("Save")
        awaitText("Brake service")
        val saved = care.values.single { it["title"]?.jsonPrimitive?.content == "Brake service" }
        assertEquals("repair", saved["category"]?.jsonPrimitive?.content)
        assertEquals("1250", saved["amount"]?.jsonPrimitive?.content)
        val savedWork =
            saved
                .getValue("actions")
                .jsonArray
                .single()
                .jsonObject
        assertEquals("engine_oil", savedWork.getValue("component").jsonPrimitive.content)
        assertEquals("replaced", savedWork.getValue("action").jsonPrimitive.content)
        compose.onNodeWithText("Engine oil · Replaced").performScrollTo().assertIsDisplayed()
    }

    @Test fun vehicleFuelPressureAirAndMaintenanceCrud() {
        launchGarage()
        screenshot("collection")
        tap("Add vehicle")
        tap("Enter manually")
        field("Vehicle name", "Tourer")
        tap("Car")
        tap("Next")
        tap("Petrol")
        tap("Dual tank (two fuel types)")
        chooseSecondVehicleFuel("CNG")
        tap("Next")
        tap("Save")
        awaitText("Tourer")
        assertEquals(
            "car",
            vehicleDetails.values
                .single()
                .getValue("kind")
                .jsonPrimitive.content,
        )
        assertEquals(
            listOf("petrol", "cng"),
            vehicleDetails.values
                .single()
                .getValue("fuel_types")
                .jsonArray
                .map { it.jsonPrimitive.content },
        )
        select()
        screenshot("overview")
        tap("Tires & air")
        tap("Set pressure")
        field("Rear · solo (PSI)", "34.5")
        tap("Save")
        awaitText("A little air, a smoother ride")
        assertEquals("34.5", pressure["rear_tire_pressure_solo"]?.jsonPrimitive?.content)
        tap("Record air fill")
        field("Odometer (km, optional)", "1234")
        confirm("Record")
        awaitText("Saved. Your garage is up to date.")
        tap("Tires & air")
        assertEquals(
            "1234",
            air.values
                .single()
                .getValue("odometer_km")
                .jsonPrimitive.content,
        )
        tap("Delete air fill 101")
        confirm("Delete")
        compose.waitForIdle()
        assertTrue(air.isEmpty())
        tap("Fuel")
        tap("Add fuel fill-up")
        field("Odometer (km)", "1234.5")
        field("Quantity (L) · tank 1", "2.5")
        field("Price per litre (₹) · tank 1", "100.1")
        pick("Fuel type", "Petrol", "Diesel")
        screenshot("fuel-editor")
        tap("Save")
        awaitText("Odometer 1234.5 km")
        assertEquals(
            "diesel",
            fuel.values
                .single()
                .getValue(
                    "items",
                ).jsonArray
                .first()
                .jsonObject
                .getValue("fuel_type")
                .jsonPrimitive.content,
        )
        screenshot("fuel-history")
        action("garage-fuel-102", "Edit")
        compose.onNodeWithText("Edit fuel fill-up").assertIsDisplayed()
        assertEquals(
            "2.5",
            compose
                .onNodeWithContentDescription(
                    "Quantity (L) · tank 1",
                ).fetchSemanticsNode()
                .config[SemanticsProperties.EditableText]
                .text,
        )
        field("Station / vendor (optional)", "Roadside")
        tap("Save")
        awaitText("Roadside")
        action("garage-fuel-102", "Delete")
        confirm("Delete")
        awaitText("No fuel fill-ups")
        tap("Maintenance")
        tap("Add maintenance")
        field("Title", "Tyre care")
        field("Amount (₹)", "499.95")
        tap("Save")
        awaitText("Tyre care")
        action("garage-care-103", "Edit")
        field("Title", "New tyre")
        tap("Save")
        awaitText("New tyre")
        screenshot("maintenance")
        action("garage-care-103", "Delete")
        screenshot("delete-confirmation", true)
        confirm("Delete")
        awaitText("Annual service")
        tap("Overview")
        tap("Delete Comet")
        confirm("Delete")
        awaitText("Your garage")
        assertFalse(vehicles.containsKey(1))
        assertTrue(care.isEmpty())
    }

    @Test fun draftRotationLargeTextKeyboardAndDiscardHideNavigation() {
        launchGarage()
        select()
        tap("Maintenance")
        tap("Add maintenance")
        field("Title", "Unsaved care")
        field("Amount (₹)", "-2")
        tap("Save")
        assertEquals(0, mutations)
        scenario!!.recreate()
        awaitText("Unsaved care")
        compose.assertNestedNavigationForLayout()
        compose
            .onNode(hasTestTag("maintenance-title") and hasSetTextAction())
            .performScrollTo()
            .performClick()
            .performImeAction()
        compose.onNode(hasTestTag("maintenance-amount") and hasSetTextAction()).assertIsFocused()
        val target =
            48 *
                InstrumentationRegistry
                    .getInstrumentation()
                    .targetContext.resources.displayMetrics.density
        compose.waitUntil(15_000) {
            compose
                .onNode(hasTestTag("maintenance-amount") and hasSetTextAction())
                .fetchSemanticsNode()
                .boundsInRoot.height >=
                target
        }
        screenshot("draft")
        compose.onNodeWithContentDescription("Back to garage").performClick()
        confirm("Cancel")
        compose.onNodeWithText("Unsaved care").assertExists()
        compose.onNodeWithContentDescription("Back to garage").performClick()
        confirm("Discard edits")
        awaitText("Annual service")
    }

    @Test fun lostSaveRequiresServerReviewAndDoesNotDuplicate() {
        launchGarage()
        select()
        tap("Maintenance")
        tap("Add maintenance")
        field("Title", "Lost receipt record")
        field("Amount (₹)", "123.45")
        loseSave =
            true
        tap("Save")
        awaitText("Review before another change")
        compose.onNodeWithText("Save").assertIsNotEnabled()
        assertEquals(1, mutations)
        compose.onNodeWithText("I reviewed the server records").assertIsNotEnabled()
        offline =
            false
        tap("Refresh server records")
        tap("View server records")
        tap("Maintenance")
        awaitText("Lost receipt record")
        screenshot("recovery")
        tap("I reviewed the server records")
        tap("Resume unsaved edits")
        tap("Cancel")
        confirm("Discard edits")
        assertEquals(1, mutations)
    }

    @Test fun receiptListExpandsAndCollapses() {
        (1L..5L).forEach { id ->
            receipts[id] =
                buildJsonObject {
                    put("id", id)
                    put("file_name", "service-$id.pdf")
                    put("content_type", "application/pdf")
                    put("size_bytes", 130257)
                    put("created_at", "2026-10-17T10:00:00Z")
                }
        }
        launchGarage()
        select()
        tap("Maintenance")
        awaitText("Receipts (5)")
        compose.onNode(hasTestTag("garage-receipt-3")).assertExists()
        compose.onNode(hasTestTag("garage-receipt-4")).assertDoesNotExist()
        screenshot("compact-receipts")
        tap("Show all 5 documents")
        compose.onNode(hasTestTag("garage-receipt-5")).assertExists()
        tap("Show fewer documents")
        compose.onNode(hasTestTag("garage-receipt-4")).assertDoesNotExist()
    }

    @Test fun receiptPickerUploadDownloadRemovalAndFailureRecovery() {
        launchGarage()
        select()
        tap("Maintenance")
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val directory = File(context.cacheDir, "receipts/test").apply { mkdirs() }
        val file = File(directory, "receipt.pdf").apply { writeText("%PDF-1.4 fixture") }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.receipts", file)
        val cancelled = resultMonitor(Intent.ACTION_OPEN_DOCUMENT, success = false)
        tap("Attach receipt to Annual service")
        compose.waitForIdle()
        assertEquals(0, mutations)
        assertEquals(1, cancelled.hits)
        instrumentation.removeMonitor(cancelled)
        val upload = resultMonitor(Intent.ACTION_OPEN_DOCUMENT, Intent().setData(uri))
        tap("Attach receipt to Annual service")
        awaitText("receipt.pdf")
        awaitText(
            Formatter
                .formatShortFileSize(context, 16),
        )
        assertEquals(1, upload.hits)
        instrumentation.removeMonitor(upload)
        screenshot("receipts")
        val output = File(directory, "download.pdf").apply { writeText("") }
        val outputUri =
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.receipts",
                output,
            )
        val save = resultMonitor(Intent.ACTION_CREATE_DOCUMENT, Intent().setData(outputUri))
        tap("Download receipt.pdf")
        awaitText("Receipt downloaded to your selected document.")
        instrumentation.removeMonitor(save)
        assertEquals("%PDF-1.4 fixture", output.readText())
        assertNull(storageCookie)
        val view = resultMonitor(Intent.ACTION_CHOOSER, success = false)
        tap("Open receipt.pdf")
        compose.waitUntil(10_000) { view.hits > 0 }
        instrumentation.removeMonitor(view)
        assertNull(storageCookie)
        tap("Remove receipt.pdf")
        confirm("Delete")
        awaitText("No receipts attached.")
        assertTrue(receipts.isEmpty())
        storageError = true
        val failed = resultMonitor(Intent.ACTION_OPEN_DOCUMENT, Intent().setData(uri))
        tap("Attach receipt to Annual service")
        awaitText("Review before another change")
        instrumentation.removeMonitor(failed)
        assertTrue(care.containsKey(10))
        tap("I reviewed the server records")
        storageError = false
        val retry = resultMonitor(Intent.ACTION_OPEN_DOCUMENT, Intent().setData(uri))
        tap("Attach receipt to Annual service")
        awaitText("receipt.pdf")
        awaitText(
            Formatter
                .formatShortFileSize(context, 16),
        )
        instrumentation.removeMonitor(retry)
    }

    @Test fun attachmentLimitsUnreadableFilesAndPickerCancellationKeepRecord() {
        launchGarage()
        select()
        tap("Maintenance")
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val file =
            File(context.cacheDir, "receipts/oversize.pdf").apply {
                parentFile!!.mkdirs()
                outputStream().use {
                    it.write(
                        ByteArray(
                            10 * 1024 * 1024 + 1,
                        ),
                    )
                }
            }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.receipts", file)
        val large = resultMonitor(Intent.ACTION_OPEN_DOCUMENT, Intent().setData(uri))
        tap("Attach receipt to Annual service")
        awaitText("Review before another change")
        instrumentation.removeMonitor(large)
        assertEquals(0, mutations)
        assertTrue(care.containsKey(10))
        tap("I reviewed the server records")
        file.delete()
        val unreadable = resultMonitor(Intent.ACTION_OPEN_DOCUMENT, Intent().setData(uri))
        tap("Attach receipt to Annual service")
        awaitText("Review before another change")
        instrumentation.removeMonitor(unreadable)
        assertEquals(0, mutations)
        assertTrue(care.containsKey(10))
    }

    @Test fun nativeDateTimePickersAndResizingPreserveDraft() {
        val size =
            shell("wm size")
                .lineSequence()
                .firstOrNull {
                    it.startsWith("Override size:")
                }?.substringAfter(": ")
        val density =
            shell("wm density")
                .lineSequence()
                .firstOrNull {
                    it.startsWith("Override density:")
                }?.substringAfter(": ")
        try {
            launchGarage()
            select()
            tap("Maintenance")
            tap("Add maintenance")
            field("Title", "Resized care")
            field("Amount (₹)", "500.25")
            compose.onNode(hasTestTag("maintenance-date")).performScrollTo().performClick()
            screenshot("date-picker", true)
            tap("Choose date")
            compose.onNode(hasTestTag("maintenance-time")).performScrollTo().performClick()
            screenshot("time-picker", true)
            confirm("Choose time")
            shell("wm size 2048x1800")
            shell("wm density 320")
            awaitText("Resized care")
            compose.onNodeWithText("500.25").performScrollTo().assertIsDisplayed()
            screenshot("resized-editor")
            tap("Save")
            awaitText("Annual service")
            assertEquals(1, mutations)
        } finally {
            shell("wm size ${size ?: "reset"}")
            shell("wm density ${density ?: "reset"}")
            compose.waitForIdle()
        }
    }
}
