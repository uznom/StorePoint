package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Usb
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroFilterChip
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroOutlinedButton
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.components.MiuixInsetDivider
import com.munzo.storepoint.ui.components.MiuixTintedIconChip
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.util.EscPosHelper
import com.munzo.storepoint.util.UsbPrinterHelper
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.extra.SuperSwitch

@Composable
fun AdminHardwareSection(viewModel: StorePointViewModel) {
    val context = LocalContext.current
    val printerType by viewModel.printerType.collectAsStateWithLifecycle()
    val printerIp by viewModel.printerIpAddress.collectAsStateWithLifecycle()
    val printerPort by viewModel.printerPort.collectAsStateWithLifecycle()
    val printerMac by viewModel.printerBtMac.collectAsStateWithLifecycle()
    val printerDeviceName by viewModel.printerDeviceName.collectAsStateWithLifecycle()
    val printerUsbIdentifier by viewModel.printerUsbIdentifier.collectAsStateWithLifecycle()
    val is80mm by viewModel.is80mmThermal.collectAsStateWithLifecycle()
    val isAutoKick by viewModel.isAutoKickDrawerEnabled.collectAsStateWithLifecycle()
    val printerHasCutter by viewModel.printerHasAutoCutter.collectAsStateWithLifecycle()
    val storeTin by viewModel.storeTin.collectAsStateWithLifecycle()
    val storeAddress by viewModel.storeAddress.collectAsStateWithLifecycle()
    val receiptHeader by viewModel.receiptHeader.collectAsStateWithLifecycle()
    val receiptFooter by viewModel.receiptFooter.collectAsStateWithLifecycle()
    val printReceiptBarcode by viewModel.printReceiptBarcode.collectAsStateWithLifecycle()
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()

    var editPrinterIp by remember(printerIp) { mutableStateOf(printerIp) }
    var editPrinterPort by remember(printerPort) { mutableStateOf(printerPort.toString()) }
    var editPrinterMac by remember(printerMac) { mutableStateOf(printerMac) }
    var editStoreTin by remember(storeTin) { mutableStateOf(storeTin) }
    var editStoreAddress by remember(storeAddress) { mutableStateOf(storeAddress) }
    var editReceiptHeader by remember(receiptHeader) { mutableStateOf(receiptHeader) }
    var editReceiptFooter by remember(receiptFooter) { mutableStateOf(receiptFooter) }
    var editPrintBarcode by remember(printReceiptBarcode) { mutableStateOf(printReceiptBarcode) }
    var showBtDevicesDialog by remember { mutableStateOf(false) }
    var showUsbDevicesDialog by remember { mutableStateOf(false) }

    // --- HARDWARE PRINTER & ESC/POS PERIPHERAL CARD ---
    HeroCard(
        modifier = Modifier.fillMaxWidth(),
        colors = HyperOsCardDefaults.cardColors(
            containerColor = HyperOsTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MiuixTintedIconChip(
                    icon = Icons.Default.Print,
                    tint = HyperOsTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "Thermal Receipt Printer & Cash Drawer",
                        fontWeight = FontWeight.Bold,
                        style = HyperOsTheme.typography.titleMedium
                    )
                    Text(
                        text = "Raw ESC/POS protocol communication for POS peripherals.",
                        style = HyperOsTheme.typography.labelSmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "Connect Bluetooth (XP-58 Plus / POS-58), USB OTG, or Network thermal receipt printers. Direct ESC/POS byte commands enable ultra-fast receipt printing and automatic solenoid cash drawer release like in Loyverse.",
                style = HyperOsTheme.typography.bodySmall,
                color = HyperOsTheme.colorScheme.onSurfaceVariant
            )

            // Printer Type selection
            Text("Connection Mode:", style = HyperOsTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val types = listOf(
                    EscPosHelper.PrinterType.SYSTEM_SPOOLER to "System Print",
                    EscPosHelper.PrinterType.BLUETOOTH_ESCPOS to "Bluetooth",
                    EscPosHelper.PrinterType.USB_ESCPOS to "USB OTG",
                    EscPosHelper.PrinterType.NETWORK_ESCPOS to "Network LAN"
                )
                types.forEach { (type, label) ->
                    val isSelected = printerType == type.name
                    HeroFilterChip(
                        selected = isSelected,
                        onClick = { viewModel.setPrinterType(type.name) },
                        label = label,
                        modifier = Modifier.weight(1f).testTag("printer_mode_${type.name}")
                    )
                }
            }

            // Bluetooth Configuration (XP-58 Plus / POS-58)
            if (printerType == EscPosHelper.PrinterType.BLUETOOTH_ESCPOS.name) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HyperOsTheme.colorScheme.surfaceContainer, HyperOsSquircleShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (printerDeviceName.isNotBlank()) "Selected: $printerDeviceName" else if (printerMac.isNotBlank()) "MAC: $printerMac" else "No Bluetooth Printer Selected",
                                fontWeight = FontWeight.Bold,
                                style = HyperOsTheme.typography.bodyMedium
                            )
                            if (printerMac.isNotBlank()) {
                                Text("Address: $printerMac", style = HyperOsTheme.typography.labelSmall, color = HyperOsTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        HeroButton(
                            onClick = { showBtDevicesDialog = true },
                            icon = Icons.Default.Search,
                            text = "Search",
                            size = HeroSize.Sm
                        )
                    }

                    Text(
                        text = "Loyverse-style one-tap pairing: tap 'Search' to pick your XP-58 Plus from paired devices (default PIN: 0000 or 1234).",
                        style = HyperOsTheme.typography.bodySmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )

                    var showManualMac by remember { mutableStateOf(false) }
                    HeroTextButton(
                        onClick = { showManualMac = !showManualMac },
                        size = HeroSize.Sm,
                        text = if (showManualMac) "Hide Manual MAC Entry" else "Advanced: Enter MAC Manually"
                    )

                    if (showManualMac) {
                        HeroInput(
                            value = editPrinterMac,
                            onValueChange = {
                                editPrinterMac = it
                                viewModel.setPrinterBluetoothMac(it)
                            },
                            label = { Text("Bluetooth MAC Address") },
                            placeholder = { Text("00:11:22:33:44:55") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                }
            }

            // USB OTG Configuration (XP-58 Plus USB)
            if (printerType == EscPosHelper.PrinterType.USB_ESCPOS.name) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HyperOsTheme.colorScheme.surfaceContainer, HyperOsSquircleShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (printerDeviceName.isNotBlank()) "Selected: $printerDeviceName" else if (printerUsbIdentifier.isNotBlank()) "USB: $printerUsbIdentifier" else "No USB Printer Selected",
                                fontWeight = FontWeight.Bold,
                                style = HyperOsTheme.typography.bodyMedium
                            )
                            if (printerUsbIdentifier.isNotBlank()) {
                                Text("Identifier: $printerUsbIdentifier", style = HyperOsTheme.typography.labelSmall, color = HyperOsTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        HeroButton(
                            onClick = { showUsbDevicesDialog = true },
                            icon = Icons.Default.Refresh,
                            text = "Scan USB",
                            size = HeroSize.Sm
                        )
                    }

                    Text(
                        text = "Connect XP-58 Plus using a standard USB printer cable + USB-OTG adapter to your Android device.",
                        style = HyperOsTheme.typography.bodySmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Network LAN Configuration
            if (printerType == EscPosHelper.PrinterType.NETWORK_ESCPOS.name) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroInput(
                        value = editPrinterIp,
                        onValueChange = {
                            editPrinterIp = it
                            viewModel.setPrinterNetworkConfig(it, editPrinterPort.toIntOrNull() ?: 9100)
                        },
                        label = { Text("Printer IP Address") },
                        placeholder = { Text("192.168.1.100") },
                        modifier = Modifier.weight(2f).testTag("printer_ip_input"),
                        singleLine = true
                    )
                    HeroInput(
                        value = editPrinterPort,
                        onValueChange = {
                            editPrinterPort = it
                            viewModel.setPrinterNetworkConfig(editPrinterIp, it.toIntOrNull() ?: 9100)
                        },
                        label = { Text("Port") },
                        placeholder = { Text("9100") },
                        modifier = Modifier.weight(1f).testTag("printer_port_input"),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }

            // Paper width, cutter and auto drawer switches (HyperOS grouped card)
            Surface(
                shape = HyperOsSquircleShape(18.dp),
                color = HyperOsTheme.colorScheme.surface,
                border = BorderStroke(0.75.dp, HyperOsTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SuperSwitch(
                        checked = is80mm,
                        onCheckedChange = { viewModel.setPaperWidth80mm(it) },
                        title = "80mm Paper Width",
                        summary = if (is80mm) "80mm Wide (48 columns)" else "58mm Standard / XP-58 Plus (32 columns)",
                        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    )
                    MiuixInsetDivider(startIndent = 14.dp)
                    SuperSwitch(
                        checked = printerHasCutter,
                        onCheckedChange = { viewModel.setPrinterHasAutoCutter(it) },
                        title = "Automatic Paper Cutter",
                        summary = if (printerHasCutter) "Enabled (Sends GS V cut command)" else "Disabled (Feed lines for XP-58 Plus manual tear bar)",
                        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    )
                    MiuixInsetDivider(startIndent = 14.dp)
                    SuperSwitch(
                        checked = isAutoKick,
                        onCheckedChange = { viewModel.setAutoKickDrawerEnabled(it) },
                        title = "Auto-Kick Drawer on Cash Sale",
                        summary = "Automatically pop drawer open upon cash checkout completion (RJ11)",
                        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroOutlinedButton(
                    onClick = {
                        viewModel.kickCashDrawer { _, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.LockOpen,
                    text = "Kick Drawer"
                )

                HeroButton(
                    onClick = {
                        viewModel.testHardwarePrinter { _, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Print,
                    text = "Test Print & Kick"
                )
            }
        }
    }

    // --- RECEIPT BRANDING, STORE TIN & BARCODE CONFIGURATION ---
    HeroCard(
        modifier = Modifier.fillMaxWidth().testTag("receipt_branding_card"),
        colors = HyperOsCardDefaults.cardColors(
            containerColor = HyperOsTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MiuixTintedIconChip(
                    icon = Icons.Default.ReceiptLong,
                    tint = HyperOsTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "Receipt Branding & Tax ID",
                        fontWeight = FontWeight.Bold,
                        style = HyperOsTheme.typography.titleMedium
                    )
                    Text(
                        text = "Custom header, footer, ${com.munzo.storepoint.data.RegionCatalog.taxIdSettingsHint(storeConfig)}, and barcode printing.",
                        style = HyperOsTheme.typography.labelSmall,
                        color = HyperOsTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HeroInput(
                value = editStoreTin,
                onValueChange = { editStoreTin = it },
                label = { Text(com.munzo.storepoint.data.RegionCatalog.taxIdFieldLabel(storeConfig)) },
                placeholder = { Text(com.munzo.storepoint.data.RegionCatalog.taxIdFieldPlaceholder(storeConfig)) },
                modifier = Modifier.fillMaxWidth().testTag("edit_store_tin_input"),
                singleLine = true
            )

            HeroInput(
                value = editStoreAddress,
                onValueChange = { editStoreAddress = it },
                label = { Text("Store Address / Branch") },
                placeholder = { Text("e.g. 123 Main Street, Suite 100") },
                modifier = Modifier.fillMaxWidth().testTag("edit_store_address_input"),
                singleLine = true
            )

            HeroInput(
                value = editReceiptHeader,
                onValueChange = { editReceiptHeader = it },
                label = { Text("Custom Receipt Header Message") },
                placeholder = { Text("Welcome to our Sari-Sari Store!") },
                modifier = Modifier.fillMaxWidth().testTag("edit_receipt_header_input"),
                singleLine = true
            )

            HeroInput(
                value = editReceiptFooter,
                onValueChange = { editReceiptFooter = it },
                label = { Text("Custom Receipt Footer Notice") },
                placeholder = { Text("Items can be returned/exchanged within 7 days.") },
                modifier = Modifier.fillMaxWidth().testTag("edit_receipt_footer_input"),
                maxLines = 2
            )

            Surface(
                shape = HyperOsSquircleShape(16.dp),
                color = HyperOsTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                SuperSwitch(
                    checked = editPrintBarcode,
                    onCheckedChange = { editPrintBarcode = it },
                    title = "Print 1D Barcode on Receipts",
                    summary = "Prints Code 128 / Code 39 barcode for quick scanner returns & shift audits",
                    insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("toggle_receipt_barcode_switch")
                )
            }

            HeroButton(
                onClick = {
                    viewModel.updateReceiptBranding(
                        tin = editStoreTin.trim(),
                        address = editStoreAddress.trim(),
                        header = editReceiptHeader.trim(),
                        footer = editReceiptFooter.trim(),
                        printBarcode = editPrintBarcode
                    )
                    Toast.makeText(context, "Receipt branding & TIN settings saved.", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth().testTag("save_receipt_branding_btn"),
                text = "Save Receipt Branding & TIN",
                icon = Icons.Default.Save
            )
        }
    }

    // --- BLUETOOTH PRINTER SELECTION DIALOG (XP-58 Plus) ---
    if (showBtDevicesDialog) {
        var refreshTrigger by remember { mutableIntStateOf(0) }
        var hasBtPermission by remember {
            mutableStateOf(
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    androidx.core.content.ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.BLUETOOTH_CONNECT
                    ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                } else true
            )
        }

        val btPermissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            hasBtPermission = isGranted
            if (isGranted) {
                refreshTrigger++
            }
        }

        val pairedPrinters = remember(hasBtPermission, refreshTrigger) {
            if (hasBtPermission) EscPosHelper.getPairedBluetoothPrinters(context) else emptyList()
        }

        ExpressiveAlertDialog(
            onDismissRequest = { showBtDevicesDialog = false },
            adaptiveSheetOnCompact = true,
            scrollable = false,
            icon = { Icon(Icons.Default.Print, contentDescription = null, tint = HyperOsTheme.colorScheme.primary) },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Select Bluetooth Printer",
                        style = ExpressiveType.headlineSmall,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { refreshTrigger++ },
                        modifier = Modifier.minTouchTarget()
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh paired list", tint = HyperOsTheme.colorScheme.primary)
                    }
                }
            },
            text = {
                if (!hasBtPermission && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroCard(
                            modifier = Modifier.fillMaxWidth(),
                            colors = HyperOsCardDefaults.cardColors(
                                containerColor = HyperOsTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    "Bluetooth Permission Required",
                                    fontWeight = FontWeight.Bold,
                                    color = HyperOsTheme.colorScheme.error,
                                    style = HyperOsTheme.typography.titleSmall
                                )
                                Text(
                                    "Android 12+ requires the Nearby Devices permission to connect to Bluetooth receipt printers.",
                                    style = HyperOsTheme.typography.bodySmall
                                )
                            }
                        }
                        HeroButton(
                            text = "Grant Bluetooth Permission",
                            onClick = { btPermissionLauncher.launch(android.Manifest.permission.BLUETOOTH_CONNECT) },
                            icon = Icons.Default.Bluetooth,
                            variant = HeroButtonVariant.Solid,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else if (pairedPrinters.isEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "No paired Bluetooth devices found.",
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "To connect your XP-58 Plus or thermal printer:\n1. Turn on the printer.\n2. Open Android Settings > Bluetooth.\n3. Pair the printer (standard PIN: 0000 or 1234).\n4. Return here and tap the Refresh button above.",
                            style = HyperOsTheme.typography.bodySmall,
                            color = HyperOsTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .hyperOsOverscrollVertical(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(pairedPrinters, key = { it.macAddress }) { device ->
                            HeroCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.setPrinterBluetoothConfig(device.macAddress, device.name)
                                        editPrinterMac = device.macAddress
                                        showBtDevicesDialog = false
                                        Toast.makeText(context, "Selected ${device.name}", Toast.LENGTH_SHORT).show()
                                    },
                                colors = HyperOsCardDefaults.cardColors(
                                    containerColor = if (printerMac == device.macAddress) {
                                        HyperOsTheme.colorScheme.primaryContainer
                                    } else {
                                        HyperOsTheme.colorScheme.surfaceContainerLow
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(device.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(device.macAddress, style = HyperOsTheme.typography.labelSmall, color = HyperOsTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (device.isLikelyPosPrinter) {
                                        Surface(
                                            shape = HyperOsSquircleShape(10.dp),
                                            color = HyperOsTheme.colorScheme.primary
                                        ) {
                                            Text(
                                                "POS / XP-58",
                                                style = HyperOsTheme.typography.labelSmall,
                                                color = HyperOsTheme.colorScheme.onPrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                HeroTextButton(onClick = { showBtDevicesDialog = false }, text = "Close")
            }
        )
    }

    // --- USB OTG THERMAL PRINTER SELECTION DIALOG ---
    if (showUsbDevicesDialog) {
        var usbRefreshTrigger by remember { mutableIntStateOf(0) }
        val usbPrinters = remember(usbRefreshTrigger) { UsbPrinterHelper.getConnectedUsbPrinters(context) }
        ExpressiveAlertDialog(
            onDismissRequest = { showUsbDevicesDialog = false },
            adaptiveSheetOnCompact = true,
            scrollable = false,
            icon = { Icon(Icons.Default.Usb, contentDescription = null, tint = HyperOsTheme.colorScheme.primary) },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Select USB Thermal Printer",
                        style = ExpressiveType.headlineSmall,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { usbRefreshTrigger++ },
                        modifier = Modifier.minTouchTarget()
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Scan USB Peripherals", tint = HyperOsTheme.colorScheme.primary)
                    }
                }
            },
            text = {
                if (usbPrinters.isEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "No USB thermal printers detected.",
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Connect your XP-58 Plus using a USB cable and USB-OTG adapter, verify the printer is turned on, and tap Scan USB again.",
                            style = HyperOsTheme.typography.bodySmall,
                            color = HyperOsTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .hyperOsOverscrollVertical(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(usbPrinters, key = { it.identifier }) { device ->
                            val rawDevice = remember(device.identifier) { UsbPrinterHelper.findDeviceByIdentifier(context, device.identifier) }
                            val hasPerm = rawDevice?.let { UsbPrinterHelper.hasPermission(context, it) } ?: false
                            HeroCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (rawDevice != null && !hasPerm) {
                                            UsbPrinterHelper.requestPermission(context, rawDevice) { granted ->
                                                if (granted) {
                                                    viewModel.setPrinterUsbConfig(device.identifier, device.displayName)
                                                    showUsbDevicesDialog = false
                                                    Toast.makeText(context, "USB Printer Connected: ${device.displayName}", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    Toast.makeText(context, "USB permission denied", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        } else {
                                            viewModel.setPrinterUsbConfig(device.identifier, device.displayName)
                                            showUsbDevicesDialog = false
                                            Toast.makeText(context, "Selected ${device.displayName}", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                colors = HyperOsCardDefaults.cardColors(
                                    containerColor = if (printerUsbIdentifier == device.identifier) {
                                        HyperOsTheme.colorScheme.primaryContainer
                                    } else {
                                        HyperOsTheme.colorScheme.surfaceContainerLow
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(device.displayName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("ID: ${device.identifier}", style = HyperOsTheme.typography.labelSmall, color = HyperOsTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (!hasPerm) {
                                        Surface(
                                            shape = HyperOsSquircleShape(10.dp),
                                            color = HyperOsTheme.colorScheme.error
                                        ) {
                                            Text(
                                                "Needs Permission",
                                                style = HyperOsTheme.typography.labelSmall,
                                                color = HyperOsTheme.colorScheme.onError,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                HeroTextButton(onClick = { showUsbDevicesDialog = false }, text = "Close")
            }
        )
    }
}
