package com.example.barometer

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import com.example.barometer.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var sensorManager: SensorManager
    private var pressureSensor: Sensor? = null

    private val viewModel: BarometerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        pressureSensor = sensorManager.getDefaultSensor(Sensor.TYPE_PRESSURE)

        if (pressureSensor == null) {
            binding.tvPressure.text = "Датчик тиску\nнедоступний"
            binding.tvPressureHpa.text = ""
            binding.tvForecast.text = "Немає даних"
        }

        setupObservers()
    }

    private fun setupObservers() {
        viewModel.currentPressure.observe(this, Observer { pressure ->
            binding.tvPressure.text = String.format("%.1f", pressure)
            binding.tvPressureHpa.text = "гПа"
        })

        viewModel.forecast.observe(this, Observer { forecast ->
            binding.tvForecast.text = forecast.label
            binding.ivForecastIcon.setImageResource(forecast.iconRes)
            binding.tvForecastDescription.text = forecast.description
            binding.tvTrend.text = forecast.trend
        })

        viewModel.pressureHistory.observe(this, Observer { history ->
            binding.chartView.setData(history)
        })
    }

    override fun onResume() {
        super.onResume()
        pressureSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_PRESSURE) {
            val pressure = event.values[0]
            viewModel.onNewPressureReading(pressure)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}