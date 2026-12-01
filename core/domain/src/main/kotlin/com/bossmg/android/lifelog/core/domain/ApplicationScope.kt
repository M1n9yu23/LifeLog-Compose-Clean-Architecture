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
package com.bossmg.android.lifelog.core.domain

import javax.inject.Qualifier

/**
 * The process-wide `CoroutineScope` for work that must finish even when the screen that started
 * it goes away (for example signing out, which uploads, signs out and wipes local data).
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope
