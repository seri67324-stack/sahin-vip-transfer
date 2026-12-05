package com.sahintaksi.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.content.Context
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.File

/** Ekranın dışarıdan MapView'e komut verebilmesi için küçük tutamaç. */
class MapController(val view: MapView) {
    fun zoomIn() = view.controller.zoomIn()
    fun zoomOut() = view.controller.zoomOut()
}

@Composable
fun rememberMapController(): MapController {
    val context = LocalContext.current
    return remember {
        Configuration.getInstance().apply {
            userAgentValue = context.packageName
            val base = File(context.cacheDir, "osmdroid")
            osmdroidBasePath = base
            osmdroidTileCache = File(base, "tiles")
        }
        val mv = MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 4.0
            maxZoomLevel = 19.5
            controller.setZoom(12.0)
            controller.setCenter(GeoPoint(AppConfig.DEFAULT_LAT, AppConfig.DEFAULT_LNG))
            // Sayfa kaydırması içindeyken harita sürüklemesi sayfayı kaydırmasın
            setOnTouchListener { v, ev ->
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                        v.parent?.requestDisallowInterceptTouchEvent(false)
                }
                false
            }
        }
        MapController(mv)
    }
}

@Composable
fun TaxiMap(
    controller: MapController,
    pickup: Place?,
    destination: Place?,
    route: RouteResult?,
    onTap: (Double, Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val mapView = controller.view
    val currentOnTap = rememberUpdatedState(onTap)

    // Haritaya dokununca alış noktası seç + telif metni
    remember(mapView) {
        mapView.overlays.add(
            MapEventsOverlay(object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                    currentOnTap.value(p.latitude, p.longitude)
                    return true
                }

                override fun longPressHelper(p: GeoPoint): Boolean = false
            })
        )
        mapView.overlays.add(CopyrightOverlay(context))
        true
    }

    // Yaşam döngüsü
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // İşaretçiler ve rota çizgisi
    LaunchedEffect(pickup, destination, route) {
        mapView.overlays.removeAll { it is Marker || it is Polyline }

        if (route != null && route.points.size >= 2) {
            val line = Polyline(mapView).apply {
                setPoints(route.points.map { GeoPoint(it.first, it.second) })
                outlinePaint.color = AColor.parseColor("#E9B93A")
                outlinePaint.strokeWidth = 9f * context.resources.displayMetrics.density / 2f
                outlinePaint.strokeCap = Paint.Cap.ROUND
            }
            mapView.overlays.add(line)
        }
        destination?.let {
            mapView.overlays.add(makeMarker(context, mapView, it, flag = true))
        }
        pickup?.let {
            mapView.overlays.add(makeMarker(context, mapView, it, flag = false))
        }
        mapView.invalidate()
    }

    // Kamera: alış noktası değişince oraya git
    LaunchedEffect(pickup?.lat, pickup?.lon) {
        val p = pickup
        if (p != null && route == null) {
            mapView.controller.animateTo(GeoPoint(p.lat, p.lon), 16.0, 600L)
        }
    }

    // Kamera: rota gelince tamamını göster
    LaunchedEffect(route) {
        val r = route ?: return@LaunchedEffect
        if (r.points.size < 2) return@LaunchedEffect
        val box = BoundingBox.fromGeoPoints(r.points.map { GeoPoint(it.first, it.second) })
        mapView.post { mapView.zoomToBoundingBox(box, true, 110) }
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}

private fun makeMarker(context: Context, map: MapView, place: Place, flag: Boolean): Marker =
    Marker(map).apply {
        position = GeoPoint(place.lat, place.lon)
        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        icon = if (flag) flagIcon(context) else pinIcon(context)
        setOnMarkerClickListener { _, _ -> true }
    }

private fun pinIcon(context: Context): Drawable {
    val d = context.resources.displayMetrics.density
    val w = (34 * d).toInt()
    val h = (46 * d).toInt()
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val cx = w / 2f
    val r = w / 2f - 2 * d
    val cy = r + 2 * d
    val path = Path().apply {
        addCircle(cx, cy, r, Path.Direction.CW)
        moveTo(cx - r * 0.82f, cy + r * 0.55f)
        lineTo(cx, h - 2 * d)
        lineTo(cx + r * 0.82f, cy + r * 0.55f)
        close()
    }
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.parseColor("#E9B93A") }
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AColor.parseColor("#1A1A1A"); style = Paint.Style.STROKE; strokeWidth = 1.6f * d
    }
    c.drawPath(path, fill)
    c.drawPath(path, stroke)
    c.drawCircle(cx, cy, r * 0.38f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.parseColor("#1A1A1A") })
    return BitmapDrawable(context.resources, bmp)
}

private fun flagIcon(context: Context): Drawable {
    val d = context.resources.displayMetrics.density
    val size = (28 * d).toInt()
    val h = (40 * d).toInt()
    val bmp = Bitmap.createBitmap(size, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.parseColor("#1A1A1A") }
    val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AColor.WHITE }
    // Direk
    c.drawRect(size / 2f - 1.5f * d, size - 2 * d, size / 2f + 1.5f * d, h.toFloat(), dark)
    // Bayrak zemini
    val box = RectF(1.5f * d, 1.5f * d, size - 1.5f * d, size - 3f * d)
    c.drawRoundRect(box, 4 * d, 4 * d, dark)
    // Damalı desen
    val cell = (box.width() - 4 * d) / 4f
    val startX = box.left + 2 * d
    val startY = box.top + 2 * d
    for (row in 0 until 3) for (col in 0 until 4) {
        if ((row + col) % 2 == 0) {
            c.drawRect(
                startX + col * cell, startY + row * cell,
                startX + (col + 1) * cell, startY + (row + 1) * cell, white
            )
        }
    }
    return BitmapDrawable(context.resources, bmp)
}
