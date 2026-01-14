package com.mdominguez.bluetoothlist

import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.pm.PackageManager

class MainActivity : AppCompatActivity() {

    private val REQUEST_BLUETOOTH_PERMISSION = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        if (needsBluetoothPermission()) {
            requestBluetoothPermission()
        } else {
            loadBluetoothDevices()
        }
    }

    private fun needsBluetoothPermission(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                ActivityCompat.checkSelfPermission(
                    this,
                    Manifest.permission.BLUETOOTH_CONNECT
                ) != PackageManager.PERMISSION_GRANTED
    }

    private fun requestBluetoothPermission() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.BLUETOOTH_CONNECT),
            REQUEST_BLUETOOTH_PERMISSION
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == REQUEST_BLUETOOTH_PERMISSION && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            loadBluetoothDevices()
        }
    }

    private fun loadBluetoothDevices() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.BLUETOOTH_CONNECT
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val bluetoothAdapter = BluetoothAdapter.getDefaultAdapter()
        val deviceList = mutableListOf<Device>()

        if (bluetoothAdapter != null && bluetoothAdapter.isEnabled) {
            val pairedDevices = bluetoothAdapter.bondedDevices

            for (singleDevice in pairedDevices) {
                val name = singleDevice.name ?: "Dispositivo desconocido"
                val mac = singleDevice.address
                deviceList.add(Device(name, mac))
            }
        }

        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        val adapter = DeviceAdapter(deviceList) { device ->
            showDeviceDialog(device)
        }

        recyclerView.adapter = adapter
    }


    private fun showDeviceDialog(device: Device) {
        val view = LayoutInflater.from(this).inflate(R.layout.device_dialog, null)

        view.findViewById<TextView>(R.id.dialogName).text = device.name
        view.findViewById<TextView>(R.id.dialogMac).text = device.mac

        AlertDialog.Builder(this)
            .setTitle("Detalles del dispositivo")
            .setView(view)
            .setPositiveButton("Cerrar",null)
            .show()
    }
}