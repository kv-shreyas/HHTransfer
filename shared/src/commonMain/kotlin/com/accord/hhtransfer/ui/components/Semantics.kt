package com.accord.hhtransfer.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/**
 * What a screen reader says for this element. Takes the text already resolved, so the caller can pass
 * `stringResource(...)`: the `semantics { }` block itself is not composable.
 */
fun Modifier.describedAs(description: String): Modifier = semantics { contentDescription = description }
