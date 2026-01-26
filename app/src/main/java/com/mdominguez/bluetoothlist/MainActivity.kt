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
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import java.io.File

class MainActivity : AppCompatActivity(), BLEconnDialog.BLEConnectionCallback {
    lateinit var bleDialog: BLEconnDialog
    private val REQUEST_CODE_BLUETOOTH = 100

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: DeviceAdapter
    private val dataset = mutableListOf<Device>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        recyclerView = findViewById(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        adapter = DeviceAdapter(dataset) { device ->
            // Convertir Device a BluetoothDevice
            val bluetoothAdapter = BluetoothAdapter.getDefaultAdapter()

            // Verificar permisos primero
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (ContextCompat.checkSelfPermission(
                        this,
                        Manifest.permission.BLUETOOTH_CONNECT
                    ) == PackageManager.PERMISSION_GRANTED
                ) {

                    val bluetoothDevice = bluetoothAdapter.getRemoteDevice(device.mac)
                    showBLEDialog(bluetoothDevice) // ← CORRECTO: Pasa BluetoothDevice

                } else {
                    // Solicitar permiso
                    ActivityCompat.requestPermissions(
                        this,
                        arrayOf(Manifest.permission.BLUETOOTH_CONNECT),
                        REQUEST_CODE_BLUETOOTH
                    )
                    Toast.makeText(this, "Necesitas permisos para conectar", Toast.LENGTH_SHORT)
                        .show()
                }
            } else {
                // Para versiones anteriores a Android 12
                val bluetoothDevice = bluetoothAdapter.getRemoteDevice(device.mac)
                showBLEDialog(bluetoothDevice) // ← CORRECTO: Pasa BluetoothDevice
            }
        }

        recyclerView.adapter = adapter
        requestBluetoothPermissionAndUpdate()
    }

    private fun requestBluetoothPermissionAndUpdate() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Android 12+ requereix BLUETOOTH_CONNECT
            Manifest.permission.BLUETOOTH_CONNECT
        } else {
            // Versions anteriors
            Manifest.permission.BLUETOOTH
        }

        if (ContextCompat.checkSelfPermission(this, permission) !=
            PackageManager.PERMISSION_GRANTED) {

            // Demanar el permís
            ActivityCompat.requestPermissions(
                this,
                arrayOf(permission),
                REQUEST_CODE_BLUETOOTH
            )
        } else {
            // Permís ja concedit - llegir dispositius
            updatePairedDevices()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == REQUEST_CODE_BLUETOOTH) {
            if (grantResults.isNotEmpty() && grantResults[0] ==
                PackageManager.PERMISSION_GRANTED) {
                // Permís concedit - llegir dispositius
                updatePairedDevices()
            } else {
                // Permís denegat
                Toast.makeText(this, "Permís necessari per a llegir Bluetooth",
                    Toast.LENGTH_SHORT).show()
            }
        }
    }


    fun updatePairedDevices() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.BLUETOOTH_CONNECT
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        // empty list
        dataset.clear()

        // update list
        val bluetoothAdapter = BluetoothAdapter.getDefaultAdapter()

        for( elem in bluetoothAdapter.bondedDevices.filter { device ->
            // Filtrar per dispositius BLE
            device.type == BluetoothDevice.DEVICE_TYPE_LE ||
                    device.type == BluetoothDevice.DEVICE_TYPE_DUAL ||
                    device.type == BluetoothDevice.DEVICE_TYPE_UNKNOWN
        } ) {
            val name = elem.name ?: "Dispositivo desconocido"
            val mac = elem.address
            // afegim element al dataset
            dataset.add( Device(name, mac) )
        }


        // Si no filtro cierto tipo de conexiones de bluetooth
        /*
        for( elem in bluetoothAdapter.bondedDevices ) {
            val name = elem.name ?: "Dispositivo desconocido"
            val mac = elem.address
            // afegim element al dataset
            dataset.add( Device(name, mac) )
        }
        */
    }

    /*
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
    */

    // DIALOG : cridar aquesta funció per mostrar-lo
////////////////////////////////////////////////
    private fun showBLEDialog(device: BluetoothDevice) {
        bleDialog = BLEconnDialog(this, device, this)
        bleDialog?.apply {
            setCancelable(false)
            setOnCancelListener {
                onConnectionCancelled()
            }
            show()
        }
    }

    // DIALOG CALLBACKS
///////////////////////////////
    override fun onConnectionSuccess(gatt: BluetoothGatt) {
        runOnUiThread {
            Toast.makeText(this, "Connectat amb èxit!", Toast.LENGTH_SHORT).show()
            // Aquí pots fer operacions amb el gatt connectat
            // Per exemple: llegir/escribre característiques
        }
    }

    override fun onConnectionFailed(error: String) {
        runOnUiThread {
            Toast.makeText(this, "Error de connexió: $error", Toast.LENGTH_LONG).show()
        }
    }

    override fun onConnectionCancelled() {
        runOnUiThread {
            Toast.makeText(this, "Connexió cancel·lada", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onReceivedImage(file: File) {
        runOnUiThread {
            val filename = file.name
            Toast.makeText(this, "Imatge rebuda: $filename", Toast.LENGTH_SHORT).show()
        }
    }

    // Aquesta callback és de l'Activity
    override fun onDestroy() {
        super.onDestroy()
        bleDialog?.dismiss()
    }
}