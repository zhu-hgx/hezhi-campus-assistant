package com.hezhi.assistant.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hezhi.assistant.data.Course
import com.hezhi.assistant.ui.theme.HezhiColors
import com.hezhi.assistant.ui.theme.LocalLowDeviceMode
import com.hezhi.assistant.ui.theme.HezhiPageTokens
import com.hezhi.assistant.ui.theme.HezhiTypography

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = HezhiPageTokens.CardShape,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    containerColor: Color = HezhiPageTokens.CardBackground,
    content: @Composable BoxScope.() -> Unit,
) {
    val low = LocalLowDeviceMode.current
    Box(
        modifier = modifier
            .then(if (low) Modifier else Modifier.shadow(elevation = HezhiPageTokens.CardElevation, shape = shape, clip = false))
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        containerColor,
                        containerColor,
                    )
                )
            )
            .border(
                width = HezhiPageTokens.StrokeWidth,
                color = HezhiPageTokens.Border,
                shape = shape,
            )
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = HezhiPageTokens.CardShape,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    containerColor: Color = HezhiPageTokens.CardBackground,
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassSurface(
        modifier = modifier,
        shape = shape,
        contentPadding = contentPadding,
        containerColor = containerColor,
    ) {
        Column(content = content)
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Box(
        modifier = modifier
            .size(42.dp)
            .then(if (LocalLowDeviceMode.current) Modifier else Modifier.shadow(HezhiPageTokens.CardElevation, CircleShape, clip = false))
            .clip(CircleShape)
            .background(if (enabled) HezhiPageTokens.CardBackground else HezhiPageTokens.DisabledButton.copy(alpha = 0.5f))
            .border(HezhiPageTokens.StrokeWidth, HezhiPageTokens.Border, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) HezhiPageTokens.PrimaryText else HezhiPageTokens.SecondaryText,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
fun ScreenHeader(
    eyebrow: String,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(HezhiColors.Jade, CircleShape)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelSmall,
                color = HezhiColors.Titanium,
                letterSpacing = 0.5.sp,
            )
        }
        Spacer(Modifier.height(7.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.displayLarge,
                color = HezhiColors.Ink,
                modifier = Modifier.weight(1f),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = HezhiColors.Titanium,
            )
        }
    }
}

@Composable
fun SectionHeading(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = HezhiColors.Ink,
            modifier = Modifier.weight(1f),
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.bodySmall,
                color = HezhiColors.Titanium2,
            )
        }
    }
}

@Composable
fun HezhiPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(HezhiPageTokens.ButtonHeight),
        shape = HezhiPageTokens.ButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = HezhiPageTokens.PrimaryButton,
            contentColor = HezhiPageTokens.PrimaryButtonContent,
            disabledContainerColor = HezhiPageTokens.DisabledButton,
            disabledContentColor = HezhiPageTokens.DisabledButtonContent,
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 0.dp),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun HezhiSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(HezhiPageTokens.ButtonHeight),
        shape = HezhiPageTokens.ButtonShape,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = HezhiPageTokens.CardBackground,
            contentColor = HezhiPageTokens.PrimaryText,
            disabledContentColor = HezhiPageTokens.SecondaryText,
        ),
        border = BorderStroke(HezhiPageTokens.StrokeWidth, HezhiPageTokens.Border),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun TagChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selection: Float = if (selected) 1f else 0f,
) {
    val weight = selection.coerceIn(0f, 1f)
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = androidx.compose.ui.graphics.lerp(HezhiPageTokens.CardBackground, HezhiPageTokens.PrimaryButton, weight),
        contentColor = androidx.compose.ui.graphics.lerp(HezhiPageTokens.SecondaryText, HezhiPageTokens.PrimaryButtonContent, weight),
        border = if (weight > 0.5f) null else BorderStroke(HezhiPageTokens.StrokeWidth, HezhiPageTokens.Border),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
        )
    }
}

enum class CalloutTone { Info, Success, Warning, Error }

@Composable
fun CalloutBox(
    text: String,
    modifier: Modifier = Modifier,
    tone: CalloutTone = CalloutTone.Info,
    icon: ImageVector? = null,
) {
    val tint = when (tone) {
        CalloutTone.Info -> HezhiColors.Titanium
        CalloutTone.Success -> HezhiColors.Jade
        CalloutTone.Warning -> HezhiColors.Amber
        CalloutTone.Error -> HezhiColors.Ember
    }
    val background = when (tone) {
        CalloutTone.Info -> HezhiColors.Paper.copy(alpha = 0.55f)
        CalloutTone.Success -> HezhiColors.JadeWash
        CalloutTone.Warning -> HezhiColors.AmberWash
        CalloutTone.Error -> HezhiColors.EmberWash
    }
    val iconVector = icon ?: when (tone) {
        CalloutTone.Info -> Icons.Rounded.Info
        CalloutTone.Success -> Icons.Rounded.CheckCircle
        CalloutTone.Warning -> Icons.Rounded.WarningAmber
        CalloutTone.Error -> Icons.Rounded.ErrorOutline
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .padding(horizontal = 13.dp, vertical = 11.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = iconVector,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(17.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (tone == CalloutTone.Info) HezhiColors.Titanium else tint,
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null,
) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(HezhiColors.Tile),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = HezhiColors.Titanium,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = HezhiColors.Ink,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = HezhiColors.Titanium,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
            if (action != null) {
                Spacer(Modifier.height(16.dp))
                action()
            }
        }
    }
}

@Composable
fun HezhiTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String?,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    enabled: Boolean = true,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    leadingIcon: ImageVector? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        label = label?.let { { Text(it, style = MaterialTheme.typography.bodySmall) } },
        placeholder = placeholder?.let {
            { Text(it, style = MaterialTheme.typography.bodyMedium, color = HezhiColors.Titanium2) }
        },
        leadingIcon = leadingIcon?.let {
            { Icon(it, contentDescription = null, tint = HezhiColors.Titanium) }
        },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else minLines,
        shape = HezhiPageTokens.ControlShape,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        textStyle = MaterialTheme.typography.bodyLarge,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = HezhiPageTokens.PrimaryButton,
            unfocusedBorderColor = HezhiPageTokens.Border,
            disabledBorderColor = HezhiPageTokens.Border,
            focusedContainerColor = HezhiPageTokens.CardBackground,
            unfocusedContainerColor = HezhiPageTokens.CardBackground,
            disabledContainerColor = HezhiPageTokens.CardBackground,
            cursorColor = HezhiPageTokens.PrimaryButton,
            focusedTextColor = HezhiColors.Ink,
            unfocusedTextColor = HezhiColors.Ink,
            focusedLabelColor = HezhiColors.Titanium,
            unfocusedLabelColor = HezhiColors.Titanium,
        ),
    )
}

data class CoursePalette(val background: Color, val accent: Color)

private val coursePalettes = listOf(
    CoursePalette(Color(0xFFE7F1EC), Color(0xFF2F7760)),
    CoursePalette(Color(0xFFF7EEE1), Color(0xFF91632F)),
    CoursePalette(Color(0xFFE8EEF8), Color(0xFF476BA3)),
    CoursePalette(Color(0xFFF4E9EC), Color(0xFF9A5E70)),
    CoursePalette(Color(0xFFECE8F6), Color(0xFF6C5DA5)),
    CoursePalette(Color(0xFFE4F1F0), Color(0xFF2E7A7A)),
    CoursePalette(Color(0xFFF3F0E7), Color(0xFF857745)),
)

fun coursePalette(key: String): CoursePalette {
    val index = (key.hashCode() and 0x7fffffff) % coursePalettes.size
    return coursePalettes[index]
}

data class CourseColorOption(
    val key: String,
    val label: String,
    val palette: CoursePalette,
)

val courseColorOptions: List<CourseColorOption> = listOf(
    "mint" to "薄荷",
    "amber" to "琥珀",
    "blue" to "雾蓝",
    "rose" to "玫瑰",
    "violet" to "紫藤",
    "teal" to "青色",
    "olive" to "橄榄",
).mapIndexed { index, (key, label) ->
    CourseColorOption(key, label, coursePalettes[index])
}

fun coursePalette(course: Course): CoursePalette {
    val chosen = course.color.takeIf { it.isNotBlank() }
        ?.let { color -> courseColorOptions.firstOrNull { it.key == color } }
    return chosen?.palette ?: coursePalette(course.name)
}

fun courseColorKeyForName(name: String): String {
    val index = (name.hashCode() and 0x7fffffff) % courseColorOptions.size
    return courseColorOptions[index].key
}

fun maskMiddle(value: String, keep: Int = 4): String {
    if (value.length <= keep * 2) return value
    return value.take(keep) + "…" + value.takeLast(keep)
}
