package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AuthProfile
import com.example.data.AuthSecurityManager
import com.example.data.db.ClientEntity
import com.example.ui.AppThemeMode
import com.example.ui.ImagePreviewDialogState
import com.example.ui.theme.BarlowSemiCondensedFamily
import com.example.ui.theme.MdSuiteTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class BadgeTone { NEUTRAL, OK, WARN, ERROR, INFO, PURPLE }

@Composable
fun MdSuiteTopBar(
    clientCount: Int,
    activeUserBadge: String,
    isWideScreen: Boolean,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onClientsClick: () -> Unit,
    onInfoClick: () -> Unit
) {
    val colors = MdSuiteTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.navyTopBar)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                // Attached official MD Suite logo
                Image(
                    painter = painterResource(id = R.drawable.md_suite_logo),
                    contentDescription = stringResource(R.string.cd_md_logo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = stringResource(R.string.app_header_title),
                        fontFamily = BarlowSemiCondensedFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.5.sp,
                        letterSpacing = 0.4.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (activeUserBadge.isNotBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF38BDF8).copy(alpha = 0.18f),
                                border = BorderStroke(0.8.dp, Color(0xFF38BDF8).copy(alpha = 0.40f))
                            ) {
                                Text(
                                    text = activeUserBadge,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF7DD3FC),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp)
                                )
                            }
                        }
                        if (!isWideScreen) {
                            LocalSecureMiniPill()
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isWideScreen) {
                    LocalSecureFullPill()
                }
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onClientsClick)
                        .testTag("topbar_clients_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF38BDF8))
                        )
                        Text(
                            text = "$clientCount",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = Color.White
                        )
                        if (isWideScreen) {
                            Text(
                                text = "clientes",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = Color(0xFFDBEAFE)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier
                        .size(40.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .testTag("topbar_theme_toggle")
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                        contentDescription = stringResource(R.string.cd_toggle_theme),
                        tint = if (isDarkTheme) Color(0xFFFDE047) else Color(0xFFE2E8F0)
                    )
                }

                IconButton(
                    onClick = onInfoClick,
                    modifier = Modifier
                        .size(40.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .testTag("topbar_info_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(R.string.cd_app_info),
                        tint = Color(0xFFE2E8F0)
                    )
                }
            }
        }
        HorizontalDivider(color = Color.White.copy(alpha = 0.12f), thickness = 1.dp)
    }
}

@Composable
private fun LocalSecureFullPill() {
    Surface(
        shape = CircleShape,
        color = Color(0xFF16A34A).copy(alpha = 0.20f),
        border = BorderStroke(1.dp, Color(0xFF4ADE80).copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Default.VerifiedUser,
                contentDescription = stringResource(R.string.cd_local_badge),
                tint = Color(0xFF4ADE80),
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = stringResource(R.string.pill_local_secure),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFDCFCE7)
            )
        }
    }
}

@Composable
private fun LocalSecureMiniPill() {
    Surface(
        shape = CircleShape,
        color = Color(0xFF16A34A).copy(alpha = 0.22f),
        border = BorderStroke(0.8.dp, Color(0xFF4ADE80).copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Default.VerifiedUser,
                contentDescription = stringResource(R.string.cd_local_badge),
                tint = Color(0xFF4ADE80),
                modifier = Modifier.size(10.dp)
            )
            Text(
                text = stringResource(R.string.pill_local_secure),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFDCFCE7)
            )
        }
    }
}

/**
 * Signature MD Suite bordered 15dp card with a crisp 6dp colored left accent stripe.
 */
@Composable
fun MdAccentCard(
    modifier: Modifier = Modifier,
    accentColor: Color = MdSuiteTheme.colors.primaryBlue,
    contentPadding: PaddingValues = PaddingValues(start = 18.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MdSuiteTheme.colors
    val shape = RoundedCornerShape(15.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .drawWithContent {
                drawContent()
                drawRect(
                    color = accentColor,
                    topLeft = Offset.Zero,
                    size = Size(6.dp.toPx(), size.height)
                )
            }
            .border(1.dp, colors.border, shape)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun MdSubCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MdSuiteTheme.colors
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceSubtle)
            .border(1.dp, colors.border, shape)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun MdLegendBanner(
    label: String,
    value: String,
    accentColor: Color = MdSuiteTheme.colors.cyan,
    trailingBadge: String? = null
) {
    val colors = MdSuiteTheme.colors
    MdAccentCard(
        accentColor = accentColor,
        contentPadding = PaddingValues(start = 16.dp, end = 12.dp, top = 9.dp, bottom = 9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.text,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!trailingBadge.isNullOrBlank()) {
                MdStatusBadge(trailingBadge, BadgeTone.INFO)
            }
        }
    }
}

@Composable
fun MdStatusBadge(
    text: String,
    tone: BadgeTone = BadgeTone.NEUTRAL,
    modifier: Modifier = Modifier
) {
    val colors = MdSuiteTheme.colors
    val (bg, fg, borderCol) = when (tone) {
        BadgeTone.OK -> Triple(colors.greenBg, colors.greenText, Color.Transparent)
        BadgeTone.WARN -> Triple(colors.amberBg, colors.amberText, Color.Transparent)
        BadgeTone.ERROR -> Triple(colors.redBg, colors.redText, Color.Transparent)
        BadgeTone.INFO -> Triple(colors.cyanSoft, colors.primaryBlue, Color.Transparent)
        BadgeTone.PURPLE -> Triple(colors.purpleBg, colors.purpleText, Color.Transparent)
        BadgeTone.NEUTRAL -> Triple(colors.surfaceSubtle, colors.mutedText, colors.border)
    }
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = bg,
        border = if (borderCol != Color.Transparent) BorderStroke(1.dp, borderCol) else null
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun <T> MdSegmentedTabs(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "seg"
) {
    val colors = MdSuiteTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceSubtle)
            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { idx, (key, label) ->
            val active = key == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (active) colors.primaryBlue else Color.Transparent)
                    .clickable { onSelect(key) }
                    .testTag("${testTagPrefix}_$idx")
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (active) Color.White else colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

data class KpiMetric(
    val label: String,
    val value: String,
    val valueColor: Color? = null,
    val accentColor: Color? = null
)

@Composable
fun MdKpiRow(
    metrics: List<KpiMetric>,
    modifier: Modifier = Modifier
) {
    val colors = MdSuiteTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        metrics.forEach { m ->
            val accent = m.accentColor ?: colors.primaryBlue
            MdAccentCard(
                modifier = Modifier.weight(1f),
                accentColor = accent,
                contentPadding = PaddingValues(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp)
            ) {
                Text(
                    text = m.label.uppercase(),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = m.value,
                    fontFamily = BarlowSemiCondensedFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = m.valueColor ?: colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun MdSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    val colors = MdSuiteTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title.uppercase(),
            fontFamily = BarlowSemiCondensedFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            letterSpacing = 0.4.sp,
            color = colors.text,
            modifier = Modifier.weight(1f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun MdEmptyState(
    icon: ImageVector,
    message: String,
    subMessage: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = MdSuiteTheme.colors
    val shape = RoundedCornerShape(15.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.5.dp, colors.border, shape)
            .padding(horizontal = 20.dp, vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.mutedText.copy(alpha = 0.7f),
            modifier = Modifier.size(34.dp)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.mutedText,
            textAlign = TextAlign.Center
        )
        if (!subMessage.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = subMessage,
                style = MaterialTheme.typography.bodySmall,
                color = colors.mutedText.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun mdTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MdSuiteTheme.colors.primaryBlue,
    unfocusedBorderColor = MdSuiteTheme.colors.border,
    focusedContainerColor = MdSuiteTheme.colors.surface,
    unfocusedContainerColor = MdSuiteTheme.colors.surfaceSubtle,
    focusedTextColor = MdSuiteTheme.colors.text,
    unfocusedTextColor = MdSuiteTheme.colors.text,
    focusedLabelColor = MdSuiteTheme.colors.primaryBlue,
    unfocusedLabelColor = MdSuiteTheme.colors.mutedText,
    cursorColor = MdSuiteTheme.colors.primaryBlue
)

@Composable
fun MdPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MdSuiteTheme.colors.primaryBlue,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    testTag: String? = null
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = Color.White
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            fontWeight = FontWeight.Bold,
            fontSize = 13.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MdSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    borderColor: Color = MdSuiteTheme.colors.border,
    textColor: Color = MdSuiteTheme.colors.text,
    icon: ImageVector? = null,
    testTag: String? = null
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.2.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MdSuiteTheme.colors.surfaceSubtle,
            contentColor = textColor
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .let { if (testTag != null) it.testTag(testTag) else it }
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = text,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MdClientDropdown(
    label: String,
    clients: List<ClientEntity>,
    selectedCode: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    emptyLabel: String = "Sin cliente asignado",
    emptyValue: String = "",
    testTag: String = "client_dropdown"
) {
    var expanded by remember { mutableStateOf(false) }
    val sortedClients = remember(clients) {
        clients.sortedBy { it.name.uppercase(Locale.ROOT) }
    }
    val selectedClient = remember(sortedClients, selectedCode) {
        sortedClients.firstOrNull { it.code == selectedCode }
    }
    val displayText = if (selectedClient != null) {
        "${selectedClient.name} · ${selectedClient.code}"
    } else {
        emptyLabel
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = displayText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = mdTextFieldColors(),
            shape = RoundedCornerShape(12.dp),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .testTag(testTag)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(MdSuiteTheme.colors.surface)
                .heightIn(max = 320.dp)
        ) {
            DropdownMenuItem(
                text = { Text(emptyLabel, fontWeight = FontWeight.SemiBold) },
                onClick = {
                    onSelect(emptyValue)
                    expanded = false
                }
            )
            sortedClients.forEach { cl ->
                DropdownMenuItem(
                    text = {
                        Text(
                            "${cl.name} · ${cl.code}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = 13.5.sp
                        )
                    },
                    onClick = {
                        onSelect(cl.code)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MdDatePickerModal(
    title: String,
    onDateSelectedISO: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val pickerState = rememberDatePickerState()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = pickerState.selectedDateMillis
                    if (millis != null) {
                        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                            timeZone = TimeZone.getTimeZone("UTC")
                        }
                        onDateSelectedISO(sdf.format(Date(millis)))
                    }
                    onDismiss()
                }
            ) { Text("Aceptar", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    ) {
        DatePicker(
            state = pickerState,
            title = {
                Text(
                    title,
                    modifier = Modifier.padding(start = 24.dp, top = 16.dp),
                    fontFamily = BarlowSemiCondensedFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        )
    }
}

@Composable
fun ImagePreviewModal(
    state: ImagePreviewDialogState,
    onShareAllPng: () -> Unit,
    onSharePdf: () -> Unit,
    onSavePagePng: (pageIndex: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MdSuiteTheme.colors
    var pageIdx by remember(state) { mutableIntStateOf(0) }
    val totalPages = state.bitmaps.size.coerceAtLeast(1)
    val safeIdx = pageIdx.coerceIn(0, totalPages - 1)
    val currentBmp = state.bitmaps.getOrNull(safeIdx) ?: return

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 700.dp),
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = state.title.uppercase(),
                        fontFamily = BarlowSemiCondensedFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.5.sp,
                        color = colors.text,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_close))
                    }
                }

                if (totalPages > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (safeIdx > 0) pageIdx = safeIdx - 1 },
                            enabled = safeIdx > 0
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Página anterior")
                        }
                        MdStatusBadge("Página ${safeIdx + 1} de $totalPages", BadgeTone.INFO)
                        IconButton(
                            onClick = { if (safeIdx < totalPages - 1) pageIdx = safeIdx + 1 },
                            enabled = safeIdx < totalPages - 1
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Página siguiente")
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                ) {
                    Image(
                        bitmap = currentBmp.asImageBitmap(),
                        contentDescription = stringResource(R.string.cd_share_image),
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MdPrimaryButton(
                        text = if (totalPages > 1) "Compartir ($totalPages)" else "Compartir PNG",
                        icon = Icons.Default.Share,
                        onClick = onShareAllPng,
                        modifier = Modifier.weight(1f),
                        testTag = "modal_share_png_btn"
                    )
                    MdSecondaryButton(
                        text = "Guardar PNG",
                        icon = Icons.Default.Download,
                        onClick = { onSavePagePng(safeIdx) },
                        modifier = Modifier.weight(1f),
                        testTag = "modal_save_png_btn"
                    )
                }
                Spacer(Modifier.height(8.dp))
                MdSecondaryButton(
                    text = if (totalPages > 1) "Exportar PDF ($totalPages págs.)" else "Compartir como PDF",
                    icon = Icons.Default.PictureAsPdf,
                    borderColor = colors.primaryBlue,
                    textColor = colors.primaryBlue,
                    onClick = onSharePdf,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "modal_share_pdf_btn"
                )
            }
        }
    }
}

@Composable
fun AppInfoDialog(
    clientCount: Int,
    inventoryCount: Int,
    authProfile: AuthProfile,
    suggestedNextMdus: String,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onLogout: () -> Unit,
    onGenerateKey: (fullName: String, email: String, username: String, onResult: (String, String, String) -> Unit) -> Unit,
    onCopyText: (String, String) -> Unit,
    onShareWa: (String) -> Unit,
    onToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MdSuiteTheme.colors
    var adminPinInput by remember { mutableStateOf("") }
    var adminUnlocked by remember { mutableStateOf(false) }
    var genFullName by remember { mutableStateOf("") }
    var genEmail by remember { mutableStateOf("") }
    var genUsername by remember { mutableStateOf("") }
    var generatedUser by remember { mutableStateOf("") }
    var generatedKey by remember { mutableStateOf("") }
    var generatedShareMsg by remember { mutableStateOf("") }

    LaunchedEffect(adminUnlocked, suggestedNextMdus) {
        if (adminUnlocked && genUsername.isBlank()) {
            genUsername = suggestedNextMdus
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "INFORMACIÓN DE LA APLICACIÓN",
                        fontFamily = BarlowSemiCondensedFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = colors.text
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_close))
                    }
                }

                MdSubCard {
                    InfoRow("Nombre", "MD SUITE MCL V5.0")
                    HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 6.dp))
                    InfoRow("Marca", "Refacciones MD")
                    HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 6.dp))
                    InfoRow("Usuario Activo", authProfile.activeUserSignature(), mono = true)
                    HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 6.dp))
                    InfoRow("Correo", authProfile.email.ifBlank { "No registrado" })
                    HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 6.dp))
                    InfoRow("Seguridad", "100% Local · PBKDF2 · Sin Internet", highlight = colors.greenText)
                    HorizontalDivider(color = colors.border, modifier = Modifier.padding(vertical = 6.dp))
                    InfoRow("Base Local", "$clientCount clientes · $inventoryCount artículos")
                }

                // Appearance / Dark Mode selector
                MdSubCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "APARIENCIA (MODO OSCURO)",
                            fontFamily = BarlowSemiCondensedFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = colors.text
                        )
                        MdStatusBadge(themeMode.label, BadgeTone.INFO)
                    }
                    Spacer(Modifier.height(8.dp))
                    MdSegmentedTabs(
                        options = AppThemeMode.entries.map { it to it.label },
                        selected = themeMode,
                        onSelect = onThemeModeChange,
                        testTagPrefix = "app_theme_mode"
                    )
                }

                MdSecondaryButton(
                    text = "Cerrar Sesión (Pedir Usuario y PIN)",
                    icon = Icons.AutoMirrored.Filled.Logout,
                    borderColor = colors.red,
                    textColor = colors.redText,
                    onClick = {
                        onDismiss()
                        onLogout()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "app_info_logout_btn"
                )

                // Admin Key Generator (Master PIN 9937)
                MdSubCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "GENERADOR DE LLAVES (ADMINISTRADOR)",
                            fontFamily = BarlowSemiCondensedFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = colors.text
                        )
                        MdStatusBadge(if (adminUnlocked) "Desbloqueado" else "PIN Admin", if (adminUnlocked) BadgeTone.OK else BadgeTone.WARN)
                    }
                    Spacer(Modifier.height(8.dp))
                    if (!adminUnlocked) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = adminPinInput,
                                onValueChange = { next -> if (next.length <= 8 && next.all { it.isDigit() }) adminPinInput = next },
                                label = { Text("PIN Administrador") },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                colors = mdTextFieldColors(),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            )
                            MdPrimaryButton(
                                text = "Abrir",
                                icon = Icons.Default.Key,
                                onClick = {
                                    if (AuthSecurityManager.isMasterAdminPin(adminPinInput)) {
                                        adminUnlocked = true
                                        onToast("Generador de llaves desbloqueado")
                                    } else {
                                        onToast("PIN de administrador incorrecto")
                                    }
                                }
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = genFullName,
                            onValueChange = { genFullName = it },
                            label = { Text("Nombre completo del usuario") },
                            singleLine = true,
                            colors = mdTextFieldColors(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = genEmail,
                            onValueChange = { genEmail = it },
                            label = { Text("Correo electrónico") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            colors = mdTextFieldColors(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = genUsername,
                            onValueChange = { genUsername = it },
                            label = { Text("Usuario (Consecutivo MDUS)") },
                            singleLine = true,
                            colors = mdTextFieldColors(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        MdPrimaryButton(
                            text = "Generar Llave de Activación",
                            icon = Icons.Default.Key,
                            onClick = {
                                onGenerateKey(genFullName, genEmail, genUsername) { normU, key, msg ->
                                    genUsername = normU
                                    generatedUser = normU
                                    generatedKey = key
                                    generatedShareMsg = msg
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (generatedKey.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            MdAccentCard(accentColor = colors.primaryBlue) {
                                Text(
                                    text = "Llave generada para $generatedUser:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.mutedText
                                )
                                Text(
                                    text = generatedKey,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 19.sp,
                                    color = colors.primaryBlue,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MdSecondaryButton(
                                        text = "Copiar",
                                        icon = Icons.Default.ContentCopy,
                                        onClick = { onCopyText(generatedShareMsg, "Llave y datos copiados") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    MdPrimaryButton(
                                        text = "Compartir",
                                        icon = Icons.Default.Share,
                                        containerColor = colors.green,
                                        onClick = { onShareWa(generatedShareMsg) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    colors.primaryBlue.copy(alpha = 0.12f),
                                    colors.cyan.copy(alpha = 0.14f)
                                )
                            )
                        )
                        .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        MdStatusBadge("CRÉDITOS DE DESARROLLO", BadgeTone.INFO)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "MCL & GEMINI",
                            fontFamily = BarlowSemiCondensedFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = colors.text
                        )
                        Text(
                            text = "MD SUITE MCL V5.0 · Refacciones MD",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.mutedText,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
    mono: Boolean = false,
    highlight: Color? = null
) {
    val colors = MdSuiteTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label.uppercase(),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = colors.mutedText
        )
        Text(
            text = value,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = if (mono) FontFamily.Monospace else MaterialTheme.typography.bodyMedium.fontFamily,
            color = highlight ?: if (mono) colors.primaryBlue else colors.text,
            textAlign = TextAlign.End,
            modifier = Modifier.padding(start = 10.dp)
        )
    }
}
