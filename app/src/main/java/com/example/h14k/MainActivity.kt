package com.example.h14k

import android.content.Context
import android.hardware.*
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            CompassScreen()
        }
    }
}

@Composable
fun CompassScreen() {

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    val rotationSensor =
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    var azimuth by rememberSaveable { mutableFloatStateOf(0f) }

    val hasSensor = rotationSensor != null

    val listener = remember {

        object : SensorEventListener {

            override fun onSensorChanged(event: SensorEvent?) {

                event?.let {

                    val rotationMatrix = FloatArray(9)

                    SensorManager.getRotationMatrixFromVector(
                        rotationMatrix,
                        it.values
                    )

                    val orientationAngles = FloatArray(3)

                    SensorManager.getOrientation(
                        rotationMatrix,
                        orientationAngles
                    )

                    val degree =
                        (Math.toDegrees(orientationAngles[0].toDouble()) + 360) % 360

                    azimuth = degree.toFloat()
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
    }

    DisposableEffect(lifecycleOwner) {

        val observer = LifecycleEventObserver { _, event ->

            when (event) {

                Lifecycle.Event.ON_RESUME -> {

                    if (hasSensor) {
                        sensorManager.registerListener(
                            listener,
                            rotationSensor,
                            SensorManager.SENSOR_DELAY_UI
                        )
                    }
                }

                Lifecycle.Event.ON_PAUSE -> {
                    sensorManager.unregisterListener(listener)
                }

                else -> {}
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            sensorManager.unregisterListener(listener)
        }
    }

    val animatedAzimuth by animateFloatAsState(
        targetValue = -azimuth,
        animationSpec = tween(500),
        label = ""
    )

    if (!hasSensor) {

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {

            Text(
                text = "Устройство не поддерживает датчик ориентации",
                color = Color.Red,
                fontSize = 20.sp
            )
        }

        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {

        Text(
            text = "Компас",
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {

            val compassSize = minOf(maxWidth, maxHeight) * 0.8f

            Box(
                modifier = Modifier
                    .size(compassSize)
                    .background(Color.DarkGray, CircleShape),
                contentAlignment = Alignment.Center
            ) {

                Canvas(
                    modifier = Modifier.fillMaxSize()
                ) {

                    rotate(animatedAzimuth) {

                        val northPath = Path().apply {

                            moveTo(size.width / 2, size.height * 0.1f)
                            lineTo(size.width * 0.45f, size.height / 2)
                            lineTo(size.width * 0.55f, size.height / 2)
                            close()
                        }

                        drawPath(
                            path = northPath,
                            color = Color.Red
                        )

                        val southPath = Path().apply {

                            moveTo(size.width / 2, size.height * 0.9f)
                            lineTo(size.width * 0.45f, size.height / 2)
                            lineTo(size.width * 0.55f, size.height / 2)
                            close()
                        }

                        drawPath(
                            path = southPath,
                            color = Color.Gray
                        )
                    }
                }

                Text(
                    text = "N",
                    color = Color.Red,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }

        Text(
            text = "Азимут: ${azimuth.roundToInt()}°",
            color = Color.White,
            fontSize = 24.sp
        )
    }
}