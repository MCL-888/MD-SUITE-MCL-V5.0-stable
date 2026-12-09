package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AuthSecurityManager
import com.example.export.ShareExportHelper
import com.example.ui.MdSuiteViewModel
import com.example.ui.components.BadgeTone
import com.example.ui.components.MdAccentCard
import com.example.ui.components.MdPrimaryButton
import com.example.ui.components.MdSecondaryButton
import com.example.ui.components.MdSectionHeader
import com.example.ui.components.MdStatusBadge
import com.example.ui.components.mdTextFieldColors
import com.example.ui.theme.BarlowSemiCondensedFamily
import com.example.ui.theme.MdSuiteTheme

@Composable
fun LoginGateScreen(viewModel: MdSuiteViewModel) {
    val colors = MdSuiteTheme.colors
    val context = LocalContext.current

    val profile by viewModel.authProfile.collectAsStateWithLifecycle()
    val suggestedMdus by viewModel.suggestedNextMdus.collectAsStateWithLifecycle()

    var showRegisterCard by rememberSaveable { mutableStateOf(false) }

    // Login inputs
    var loginUser by rememberSaveable { mutableStateOf(profile.username) }
    var loginPin by rememberSaveable { mutableStateOf("") }
    var loginPinVisible by rememberSaveable { mutableStateOf(false) }

    // Activation inputs
    var actFullName by rememberSaveable { mutableStateOf("") }
    var actEmail by rememberSaveable { mutableStateOf("") }
    var actUsername by rememberSaveable { mutableStateOf("") }
    var actKey by rememberSaveable { mutableStateOf("") }
    var actPin1 by rememberSaveable { mutableStateOf("") }
    var actPin2 by rememberSaveable { mutableStateOf("") }
    var actPinVisible by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(profile.username) {
        if (loginUser.isBlank() && profile.username.isNotBlank() && profile.username != "DEMO") {
            loginUser = profile.username
        }
    }

    LaunchedEffect(showRegisterCard, suggestedMdus) {
        if (showRegisterCard && actUsername.isBlank()) {
            actUsername = suggestedMdus
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Navy Hero Header with attached official MD logo
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.navyTopBar,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.md_suite_logo),
                        contentDescription = stringResource(R.string.cd_md_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(13.dp))
                    )
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "MD SUITE MCL V5.0",
                            fontFamily = BarlowSemiCondensedFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp,
                            letterSpacing = 0.5.sp,
                            color = Color.White
                        )
                        Text(
                            text = "Refacciones MD · Acceso y Activación Local",
                            fontSize = 12.5.sp,
                            color = Color(0xFF93C5FD),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (!showRegisterCard) {
                // SIGN IN CARD
                MdAccentCard(accentColor = colors.primaryBlue) {
                    MdSectionHeader(
                        title = "Iniciar Sesión",
                        trailing = {
                            MdStatusBadge(
                                text = if (profile.activated && profile.username.isNotBlank()) profile.username else "Master / Demo",
                                tone = BadgeTone.OK
                            )
                        }
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (profile.activated && profile.username.isNotBlank()) {
                            "Usuario activado: ${profile.fullName} (${profile.username}). Ingresa tu Usuario y tu PIN, o prueba el Modo Demo por 2 horas."
                        } else {
                            "Ingresa con tu Usuario y PIN (Usuario Master AMACAL o cuenta activada MDUS), activa tu llave o usa el Modo Demo por 2 horas."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText
                    )
                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = loginUser,
                        onValueChange = { loginUser = it },
                        label = { Text("Usuario (Ej. AMACAL o MDUS-001)") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        colors = mdTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_user_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = loginPin,
                        onValueChange = { next -> if (next.length <= 8 && next.all { it.isDigit() }) loginPin = next },
                        label = { Text("PIN (4 a 8 dígitos)") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { loginPinVisible = !loginPinVisible }) {
                                Icon(
                                    imageVector = if (loginPinVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (loginPinVisible) "Ocultar PIN" else "Mostrar PIN"
                                )
                            }
                        },
                        visualTransformation = if (loginPinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { viewModel.submitUserPinLogin(loginUser, loginPin) }
                        ),
                        singleLine = true,
                        colors = mdTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_pin_input")
                    )
                    Spacer(Modifier.height(14.dp))
                    MdPrimaryButton(
                        text = "Entrar a MD SUITE MCL V5.0",
                        icon = Icons.AutoMirrored.Filled.Login,
                        onClick = { viewModel.submitUserPinLogin(loginUser, loginPin) },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "login_submit_btn"
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MdSecondaryButton(
                            text = "Modo Demo (2h)",
                            icon = Icons.Default.PlayArrow,
                            onClick = { viewModel.startDemoSession2Hours() },
                            modifier = Modifier.weight(1f),
                            testTag = "login_demo_btn"
                        )
                        MdSecondaryButton(
                            text = "Activar Llave",
                            icon = Icons.Default.Key,
                            onClick = { showRegisterCard = true },
                            modifier = Modifier.weight(1f),
                            testTag = "login_switch_activate_btn"
                        )
                    }
                }
            } else {
                // INITIAL ACTIVATION CARD
                MdAccentCard(accentColor = colors.cyan) {
                    MdSectionHeader(
                        title = "1. Registro y Activación Inicial",
                        trailing = { MdStatusBadge("1.ª vez", BadgeTone.INFO) }
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Completa tu Nombre completo, Correo electrónico y Usuario. Solicita tu llave al WhatsApp 9616996331 o correo alberto.macalb@gmail.com y luego ingrésala aquí junto con tu PIN.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.mutedText
                    )
                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = actFullName,
                        onValueChange = { actFullName = it },
                        label = { Text("Nombre completo") },
                        placeholder = { Text("Ej. Juan Pérez López") },
                        singleLine = true,
                        colors = mdTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("act_fullname_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = actEmail,
                        onValueChange = { actEmail = it },
                        label = { Text("Correo electrónico") },
                        placeholder = { Text("correo@ejemplo.com") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        colors = mdTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("act_email_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = actUsername,
                        onValueChange = { actUsername = it },
                        label = { Text("Usuario (código o identificador)") },
                        placeholder = { Text("Ej. MDUS-001") },
                        singleLine = true,
                        colors = mdTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("act_username_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MdPrimaryButton(
                            text = "Compartir Solicitud",
                            icon = Icons.Default.Share,
                            containerColor = colors.green,
                            onClick = {
                                val u = AuthSecurityManager.normalizeMdUserCode(actUsername).ifBlank { suggestedMdus }
                                actUsername = u
                                if (actFullName.isBlank() || actEmail.isBlank()) {
                                    viewModel.notifyToast("Completa Nombre completo, Correo y Usuario primero")
                                } else {
                                    val msg = AuthSecurityManager.buildActivationRequestMessage(actFullName, actEmail, u)
                                    ShareExportHelper.shareTextViaAndroidMenu(
                                        context,
                                        msg,
                                        "Solicitud de Llave de Activación - $u"
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "act_req_wa_btn"
                        )
                        MdSecondaryButton(
                            text = "Solicitar Correo",
                            icon = Icons.Default.Email,
                            onClick = {
                                val u = AuthSecurityManager.normalizeMdUserCode(actUsername).ifBlank { suggestedMdus }
                                actUsername = u
                                if (actFullName.isBlank() || actEmail.isBlank()) {
                                    viewModel.notifyToast("Completa Nombre completo, Correo y Usuario primero")
                                } else {
                                    val msg = AuthSecurityManager.buildActivationRequestMessage(actFullName, actEmail, u)
                                    ShareExportHelper.sendEmail(
                                        context = context,
                                        to = AuthSecurityManager.ADMIN_CONTACT_EMAIL,
                                        subject = "Solicitud de Llave de Activación - $u",
                                        body = msg
                                    )
                                    viewModel.notifyToast("Solicitud copiada para correo")
                                }
                            },
                            modifier = Modifier.weight(1f),
                            testTag = "act_req_email_btn"
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = actKey,
                        onValueChange = { actKey = it.uppercase() },
                        label = { Text("Llave de activación") },
                        placeholder = { Text("Ej. MD-XXXX-XXXX") },
                        singleLine = true,
                        colors = mdTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("act_key_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = actPin1,
                            onValueChange = { next -> if (next.length <= 8 && next.all { it.isDigit() }) actPin1 = next },
                            label = { Text("Crea tu PIN") },
                            visualTransformation = if (actPinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            colors = mdTextFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("act_pin1_input")
                        )
                        OutlinedTextField(
                            value = actPin2,
                            onValueChange = { next -> if (next.length <= 8 && next.all { it.isDigit() }) actPin2 = next },
                            label = { Text("Confirmar PIN") },
                            trailingIcon = {
                                IconButton(onClick = { actPinVisible = !actPinVisible }) {
                                    Icon(
                                        imageVector = if (actPinVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (actPinVisible) "Ocultar PIN" else "Mostrar PIN"
                                    )
                                }
                            },
                            visualTransformation = if (actPinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            colors = mdTextFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("act_pin2_input")
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    MdPrimaryButton(
                        text = "Activar Aplicación y Guardar PIN",
                        icon = Icons.Default.Key,
                        onClick = {
                            viewModel.completeInitialActivation(
                                fullName = actFullName,
                                email = actEmail,
                                rawUsername = actUsername,
                                keyEntered = actKey,
                                pin1 = actPin1,
                                pin2 = actPin2
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "act_complete_btn"
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MdSecondaryButton(
                            text = "Probar Demo (2h)",
                            onClick = { viewModel.startDemoSession2Hours() },
                            modifier = Modifier.weight(1f)
                        )
                        MdSecondaryButton(
                            text = "Volver a Login",
                            onClick = { showRegisterCard = false },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
