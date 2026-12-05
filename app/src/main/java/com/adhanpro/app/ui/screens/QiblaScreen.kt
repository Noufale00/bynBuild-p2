package com.adhanpro.app.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.adhanpro.app.domain.model.UserSettings
import com.adhanpro.app.ui.theme.*
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun QiblaScreen(
    settings: UserSettings,
    qiblaBearing: Double,
    distanceKm: Double
) {
    val context = LocalContext.current
    val isArabic = settings.language.isArabic

    var azimuth by remember { mutableFloatStateOf(0f) }
    var hasCompassSensor by remember { mutableStateOf(true) }
    var needsCalibration by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationSensor == null && (accelSensor == null || magnetSensor == null)) {
            hasCompassSensor = false
            return@DisposableEffect onDispose {}
        }

        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasMagnet = false
        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        var smoothedAzimuth = 0f

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                var rawDeg: Float? = null
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        rawDeg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        hasGravity = true
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        hasMagnet = true
                    }
                }

                if (rawDeg == null && hasGravity && hasMagnet) {
                    if (SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        rawDeg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                    }
                }

                rawDeg?.let { deg ->
                    val normalized = (deg + 360f) % 360f
                    // Shortest-angle low-pass smoothing
                    var delta = normalized - smoothedAzimuth
                    if (delta > 180f) delta -= 360f
                    if (delta < -180f) delta += 360f
                    smoothedAzimuth = (smoothedAzimuth + 0.15f * delta + 360f) % 360f
                    azimuth = smoothedAzimuth
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD || sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    needsCalibration = accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
                        accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW
                }
            }
        }

        if (rotationSensor != null) {
            sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        } else {
            accelSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
            magnetSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        }

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    val animatedDialRotation by animateFloatAsState(
        targetValue = if (hasCompassSensor) -azimuth else 0f,
        animationSpec = tween(durationMillis = 150),
        label = "compass_dial"
    )

    val qiblaRelativeAngle = ((qiblaBearing.toFloat() - azimuth) + 360f) % 360f
    val isAligned = hasCompassSensor && (qiblaRelativeAngle < 5f || qiblaRelativeAngle > 355f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = if (isArabic) "اتجاه القبلة الشريفة" else "Qibla Direction",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = settings.localizedCityName(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (!hasCompassSensor) {
            Card(
                colors = CardDefaults.cardColors(containerColor = StatusWarning.copy(alpha = 0.15f)),
                border = BorderStroke(1.dp, StatusWarning),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Warning, contentDescription = null, tint = StatusWarning)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isArabic) {
                            "جهازك لا يحتوي على حساس البوصلة المغناطيسية. يظهر أدناه الاتجاه الجغرافي الثابت للقبلة (${qiblaBearing.roundToInt()}° من الشمال)."
                        } else {
                            "Your device lacks a magnetometer sensor. Showing static Qibla bearing (${qiblaBearing.roundToInt()}° from True North)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        } else if (needsCalibration) {
            Card(
                colors = CardDefaults.cardColors(containerColor = StatusWarning.copy(alpha = 0.15f)),
                border = BorderStroke(1.dp, StatusWarning),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Explore, contentDescription = null, tint = StatusWarning)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isArabic) {
                            "يرجى معايرة البوصلة بتحريك الهاتف على شكل رقم (8) بعيداً عن المعادن."
                        } else {
                            "Compass accuracy is low. Move your phone in a figure-8 motion to calibrate."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        // Compass Canvas
        Box(
            modifier = Modifier
                .size(280.dp)
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            val ringColor = if (isAligned) StatusSuccess else GoldPrimary
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f - 12f

                // Outer Circle
                drawCircle(
                    color = EmeraldCard,
                    radius = radius,
                    center = center
                )
                drawCircle(
                    color = ringColor,
                    radius = radius,
                    center = center,
                    style = Stroke(width = 6f)
                )

                // Rotate dial with North
                rotate(degrees = animatedDialRotation, pivot = center) {
                    // Tick marks
                    for (deg in 0 until 360 step 15) {
                        val isMajor = deg % 90 == 0
                        val tickLen = if (isMajor) 20f else 10f
                        rotate(degrees = deg.toFloat(), pivot = center) {
                            drawLine(
                                color = if (deg == 0) StatusError else GoldMuted,
                                start = Offset(center.x, center.y - radius + 6f),
                                end = Offset(center.x, center.y - radius + 6f + tickLen),
                                strokeWidth = if (isMajor) 5f else 2f
                            )
                        }
                    }

                    // Qibla Needle pointing toward Kaaba bearing
                    rotate(degrees = qiblaBearing.toFloat(), pivot = center) {
                        val needlePath = Path().apply {
                            moveTo(center.x, center.y - radius + 28f)
                            lineTo(center.x - 16f, center.y)
                            lineTo(center.x + 16f, center.y)
                            close()
                        }
                        drawPath(
                            path = needlePath,
                            color = if (isAligned) StatusSuccess else GoldBright
                        )
                        // Kaaba square indicator at tip
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset(center.x - 10f, center.y - radius + 24f),
                            size = androidx.compose.ui.geometry.Size(20f, 20f)
                        )
                    }
                }

                // Center pivot
                drawCircle(color = GoldPrimary, radius = 10f, center = center)
            }
        }

        // Info Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isArabic) "زاوية القبلة" else "Qibla Angle",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${qiblaBearing.roundToInt()}°",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isArabic) "المسافة لمكة" else "To Makkah",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${distanceKm.roundToInt()} km",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (isAligned) {
            Surface(
                color = StatusSuccess.copy(alpha = 0.2f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StatusSuccess)
            ) {
                Text(
                    text = if (isArabic) "أنت متجه نحو القبلة تماماً" else "You are facing the Qibla",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    color = StatusSuccess,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
