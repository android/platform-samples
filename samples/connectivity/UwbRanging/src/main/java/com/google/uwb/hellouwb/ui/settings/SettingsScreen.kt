/*
 *
 * Copyright (C) 2022 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

package com.google.uwb.hellouwb.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.google.uwb.hellouwb.data.AppSettings
import com.google.uwb.hellouwb.data.ConfigType
import com.google.uwb.hellouwb.data.DeviceType
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun SettingsScreen(
    uiState: AppSettings,
    updateDeviceDisplayName: (String) -> Unit,
    updateDeviceType: (DeviceType) -> Unit,
    updateConfigType: (ConfigType) -> Unit,
    updateSensorFusionEnabled: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    Scaffold(
        topBar = { CenterAlignedTopAppBar(
            title = { Text("Device Settings") },
            modifier = modifier
        ) },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = modifier
    ) { innerPadding ->
    val focusManager = LocalFocusManager.current
    Column(
        modifier = Modifier
          .padding(innerPadding)
          .fillMaxWidth()
          .fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
    )
    {
        Text("Display Name")
        var fieldValue by remember { mutableStateOf(uiState.deviceDisplayName) }
        OutlinedTextField(
            fieldValue,
            onValueChange = { fieldValue = it },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions =
            KeyboardActions(
                onDone = {
                    updateDeviceDisplayName(fieldValue)
                    focusManager.clearFocus(true)
                }
            ),
            singleLine = true
        )

        Row {
            Column (horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Device Type:", Modifier.padding(20.dp))
                Row(Modifier.padding(5.dp)) {
                    val selectedValue = remember { mutableStateOf(uiState.deviceType) }
                    Column(Modifier.width(120.dp)) {
                        RadioButton(
                            selected = selectedValue.value == DeviceType.CONTROLLER,
                            onClick = {
                                updateDeviceType(DeviceType.CONTROLLER)
                                selectedValue.value = DeviceType.CONTROLLER
                            },
                        )
                        Text("Controller")
                    }
                    Column(Modifier.width(120.dp)) {
                        RadioButton(
                            selected = selectedValue.value == DeviceType.CONTROLEE,
                            onClick = {
                                updateDeviceType(DeviceType.CONTROLEE)
                                selectedValue.value = DeviceType.CONTROLEE
                            }
                        )
                        Text("Controlee")
                    }
                }
                Text("Config Type:", Modifier.padding(20.dp))
                Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val selectedValue = remember { mutableStateOf(uiState.configType) }
                    Row(
                        modifier = Modifier.fillMaxWidth(), // Increased width for better spacing
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedValue.value == ConfigType.CONFIG_UNICAST_DS_TWR,
                            onClick = {
                                val newType = ConfigType.CONFIG_UNICAST_DS_TWR
                                updateConfigType(newType)
                                selectedValue.value = newType
                            }
                        )
                        Text("Static Unicast")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(), // Increased width for better spacing
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedValue.value == ConfigType.CONFIG_MULTICAST_DS_TWR,
                            onClick = {
                                val newType = ConfigType.CONFIG_MULTICAST_DS_TWR
                                updateConfigType(newType)
                                selectedValue.value = newType
                            }
                        )
                        Text("Static Multicast")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(), // Increased width for better spacing
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedValue.value == ConfigType.CONFIG_PROVISIONED_UNICAST,
                            onClick = {
                                val newType = ConfigType.CONFIG_PROVISIONED_UNICAST
                                updateConfigType(newType)
                                selectedValue.value = newType
                            }
                        )
                        Text("Provisioned Unicast")
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Sensor Fusion", Modifier.padding(end = 12.dp))
            val context = LocalContext.current
            var sensorFusionEnabled by remember { mutableStateOf(uiState.sensorFusionEnabled) }
            // Sensor fusion uses ARCore, which needs the camera. Only ask for the camera permission
            // when the user opts in, so the baseline UWB ranging flow never prompts for it.
            val cameraPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) {
                    updateSensorFusionEnabled(true)
                    sensorFusionEnabled = true
                } else {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(
                            message = "Camera permission is required for sensor fusion",
                            duration = SnackbarDuration.Long,
                        )
                    }
                }
            }
            Switch(
                checked = sensorFusionEnabled,
                onCheckedChange = { enabled ->
                    if (
                        enabled &&
                        context.checkSelfPermission(Manifest.permission.CAMERA) !=
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    } else {
                        updateSensorFusionEnabled(enabled)
                        sensorFusionEnabled = enabled
                    }
                },
            )
        }
    }
        }
}

@Preview
@Composable
fun PreviewSettingsScreen() {
    SettingsScreen(
        AppSettings.newBuilder()
            .setDeviceDisplayName("UWB")
            .setDeviceType(DeviceType.CONTROLEE)
            .setConfigType(ConfigType.CONFIG_PROVISIONED_UNICAST)
            .setSensorFusionEnabled(true)
            .build(),
        {},
        {},
        {},
        {}
    )
}
