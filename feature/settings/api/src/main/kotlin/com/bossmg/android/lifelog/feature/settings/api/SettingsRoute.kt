/*
 * Copyright 2026 MinGyu
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.bossmg.android.lifelog.feature.settings.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The settings screen: appearance, account and sync, and the daily reminder. The serial name is
 * pinned, so moving the class does not change the route string Navigation stores.
 */
@Serializable
@SerialName("settings")
data object SettingsRoute
