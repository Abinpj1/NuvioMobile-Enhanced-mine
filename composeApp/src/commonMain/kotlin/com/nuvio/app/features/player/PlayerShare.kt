package com.nuvio.app.features.player

import androidx.compose.runtime.Composable

/** Returns a function that opens the system share sheet with the given text. */
@Composable
expect fun rememberPlayerShareAction(): (String) -> Unit
