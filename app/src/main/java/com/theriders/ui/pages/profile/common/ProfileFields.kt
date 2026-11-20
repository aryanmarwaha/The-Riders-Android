package com.theriders.ui.pages.profile.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.theriders.ui.theme.contants.CoralRed
import com.theriders.ui.theme.contants.CyberCyan
import com.theriders.ui.theme.contants.GraphiteSlate
import com.theriders.ui.theme.contants.ObsidianBlack
import com.theriders.ui.theme.contants.SteelGray

/** Hint colour under a field. */
enum class FieldTone { NEUTRAL, GOOD, BAD }

/**
 * Labelled text field of the profile forms: label above, optional [prefix] ("@"), counter when [maxLength] is set,
 * and a [hint] line below whose colour follows [tone].
 */
@Composable
fun ProfileTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    prefix: String? = null,
    hint: String? = null,
    tone: FieldTone = FieldTone.NEUTRAL,
    maxLength: Int? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.Sentences,
    password: Boolean = false,
    enabled: Boolean = true,
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor = when {
        tone == FieldTone.BAD -> CoralRed
        focused -> CyberCyan
        else -> GraphiteSlate
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel(label, modifier = Modifier.weight(1f))
            if (maxLength != null) Text(
                "${value.length}/$maxLength",
                style = ProfileText.small.copy(color = SteelGray)
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = if (singleLine) 52.dp else 96.dp)
                .background(ObsidianBlack, RoundedCornerShape(14.dp))
                .border(if (focused) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = if (singleLine) 0.dp else 12.dp),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
        ) {
            if (prefix != null) Text(prefix, style = ProfileText.body.copy(color = SteelGray))
            Box(Modifier.weight(1f)) {
                if (value.isEmpty() && placeholder != null) Text(
                    placeholder,
                    style = ProfileText.body.copy(color = SteelGray)
                )
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = singleLine,
                    minLines = minLines,
                    textStyle = ProfileText.body,
                    cursorBrush = SolidColor(CyberCyan),
                    visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (password) KeyboardType.Password else keyboardType,
                        capitalization = capitalization,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused }
                        .semantics {
                            contentDescription = label
                            if (tone == FieldTone.BAD && hint != null) error(hint)
                        },
                )
            }
        }
        if (hint != null) {
            Text(
                hint,
                style = ProfileText.small.copy(
                    color = when (tone) {
                        FieldTone.NEUTRAL -> SteelGray
                        FieldTone.GOOD -> Color(0xFF34D399)
                        FieldTone.BAD -> CoralRed
                    }
                ),
            )
        }
    }
}
