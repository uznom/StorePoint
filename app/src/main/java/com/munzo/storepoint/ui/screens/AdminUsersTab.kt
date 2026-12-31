package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.data.User
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import com.munzo.storepoint.util.SecurityHelper
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

// Staff user lists tab
@Composable
fun UsersTab(
    users: List<User>,
    onDelete: (String) -> Unit,
    onAddClick: () -> Unit,
    onEdit: (User) -> Unit,
    onPrintBadge: (User) -> Unit,
    viewModel: StorePointViewModel? = null,
    onResetPin: ((User, String) -> Unit)? = null
) {
    val context = LocalContext.current
    var userToResetPin by remember { mutableStateOf<User?>(null) }
    var newPinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Staff Roles & Access",
                style = ExpressiveType.titleMedium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            HeroButton(
                onClick = onAddClick,
                text = "Register Staff",
                icon = Icons.Default.PersonAdd,
                modifier = Modifier.testTag("add_user_button")
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .hyperOsOverscrollVertical(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(users) { usr ->
                Surface(
                    shape = HyperOsSquircleShape(18.dp),
                    color = HyperOsTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            val containerCol = when (usr.role) {
                                "ADMIN" -> HyperOsTheme.colorScheme.primaryContainer
                                "INVENTORY" -> HyperOsTheme.colorScheme.tertiaryContainer
                                else -> HyperOsTheme.colorScheme.secondaryContainer
                            }
                            val contentCol = when (usr.role) {
                                "ADMIN" -> HyperOsTheme.colorScheme.onPrimaryContainer
                                "INVENTORY" -> HyperOsTheme.colorScheme.onTertiaryContainer
                                else -> HyperOsTheme.colorScheme.onSecondaryContainer
                            }
                            val iconVec = when (usr.role) {
                                "ADMIN" -> Icons.Default.AdminPanelSettings
                                "INVENTORY" -> Icons.Default.Inventory2
                                else -> Icons.Default.Badge
                            }
                            Surface(
                                shape = CircleShape,
                                color = containerCol,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = iconVec,
                                        contentDescription = null,
                                        tint = contentCol,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(usr.username.uppercase(), fontWeight = FontWeight.Bold)
                                Text("Assigned Role: ${usr.role}", style = HyperOsTheme.typography.labelSmall)
                                Text(
                                    text = if (usr.barcodeId.isNotEmpty()) "ID Barcode: ${usr.barcodeId}" else "No Barcode Badge",
                                    style = HyperOsTheme.typography.labelSmall,
                                    color = if (usr.barcodeId.isNotEmpty()) HyperOsTheme.colorScheme.primary else HyperOsTheme.colorScheme.outline
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            UserActionCircleButton(
                                icon = Icons.Default.QrCode,
                                contentDescription = "Export & Print Cashier ID Badge",
                                containerColor = HyperOsTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                contentColor = HyperOsTheme.colorScheme.primary,
                                onClick = { onPrintBadge(usr) },
                                modifier = Modifier.testTag("print_user_${usr.username}")
                            )

                            UserActionCircleButton(
                                icon = Icons.Default.Edit,
                                contentDescription = "Edit Staff Barcode & Credentials",
                                containerColor = HyperOsTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                contentColor = HyperOsTheme.colorScheme.secondary,
                                onClick = { onEdit(usr) },
                                modifier = Modifier.testTag("edit_user_${usr.username}")
                            )

                            UserActionCircleButton(
                                icon = Icons.Default.LockReset,
                                contentDescription = "Reset PIN",
                                containerColor = HyperOsTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                                contentColor = HyperOsTheme.colorScheme.tertiary,
                                onClick = {
                                    userToResetPin = usr
                                    newPinInput = ""
                                    confirmPinInput = ""
                                    pinError = null
                                },
                                modifier = Modifier.testTag("reset_pin_btn_${usr.username}")
                            )

                            // Protect standard default admin and last remaining admin profile from deletion
                            if (usr.username != "admin" && (usr.role != "ADMIN" || users.count { it.role == "ADMIN" } > 1)) {
                                UserActionCircleButton(
                                    icon = Icons.Default.Delete,
                                    contentDescription = "Delete Staff",
                                    containerColor = HyperOsTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                                    contentColor = HyperOsTheme.colorScheme.error,
                                    onClick = { onDelete(usr.username) },
                                    modifier = Modifier.testTag("delete_user_${usr.username}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Quick Admin PIN Reset Dialog
    userToResetPin?.let { targetUser ->
        ExpressiveAlertDialog(
            onDismissRequest = { userToResetPin = null },
            icon = {
                Icon(Icons.Default.LockReset, contentDescription = null)
            },
            title = {
                Text("Reset Staff PIN: @${targetUser.username}")
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Assign a new ${SecurityHelper.PIN_LENGTH}-digit numeric PIN for ${targetUser.username} (${targetUser.role}):",
                        style = HyperOsTheme.typography.bodySmall
                    )

                    HeroInput(
                        value = newPinInput,
                        onValueChange = {
                            if (it.length <= SecurityHelper.PIN_LENGTH && it.all { c -> c.isDigit() }) {
                                newPinInput = it
                                pinError = null
                            }
                        },
                        label = { Text("New ${SecurityHelper.PIN_LENGTH}-Digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("new_pin_input")
                    )

                    HeroInput(
                        value = confirmPinInput,
                        onValueChange = {
                            if (it.length <= SecurityHelper.PIN_LENGTH && it.all { c -> c.isDigit() }) {
                                confirmPinInput = it
                                pinError = null
                            }
                        },
                        label = { Text("Confirm New PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("confirm_pin_input")
                    )

                    pinError?.let { err ->
                        Text(err, color = HyperOsTheme.colorScheme.error, style = HyperOsTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                HeroButton(
                    onClick = {
                        if (!SecurityHelper.isValidPin(newPinInput)) {
                            pinError = "PIN must be exactly ${SecurityHelper.PIN_LENGTH} digits."
                            return@HeroButton
                        }
                        if (newPinInput != confirmPinInput) {
                            pinError = "PIN entries do not match."
                            return@HeroButton
                        }
                        if (onResetPin != null) {
                            onResetPin(targetUser, newPinInput)
                        } else if (viewModel != null) {
                            viewModel.resetUserPin(targetUser.username, newPinInput) { _, msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            Toast.makeText(context, "PIN successfully updated for @${targetUser.username}", Toast.LENGTH_SHORT).show()
                        }
                        userToResetPin = null
                    },
                    text = "Save New PIN",
                    modifier = Modifier.testTag("save_reset_pin_btn")
                )
            },
            dismissButton = {
                HeroTextButton(onClick = { userToResetPin = null }, text = "Cancel")
            }
        )
    }
}

@Composable
private fun UserActionCircleButton(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        modifier = modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
