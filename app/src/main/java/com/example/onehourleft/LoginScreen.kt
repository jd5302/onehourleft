package com.example.onehourleft

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.onehourleft.viewmodel.AuthViewModel

private const val DESIGN_W = 824f
private const val DESIGN_H = 412f

private val ErrorGradient = Brush.horizontalGradient(listOf(Color(0xFFFF0004), Color(0xFFB4B4B4)))

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onLeave: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()
    var isSignUp by rememberSaveable { mutableStateOf(false) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    fun switchMode(signUp: Boolean) {
        isSignUp = signUp
        password = ""
        confirmPassword = ""
        viewModel.clearMessage()
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White).clipToBounds()) {
        val w = maxWidth
        val h = maxHeight
        fun x(v: Float): Dp = w * (v / DESIGN_W)
        fun y(v: Float): Dp = h * (v / DESIGN_H)
        fun fs(v: Float): TextUnit = (w.value * v / DESIGN_W).sp

        Image(
            painter = painterResource(R.drawable.bg_library),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize().alpha(0.7f),
        )
        Box(Modifier.size(x(824f), y(412f)).background(Color.Black.copy(alpha = 0.13f)))
        Image(
            painter = painterResource(R.drawable.mascot_dragon_load),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.offset(x(734f), y(0f)).size(x(90f), y(108f)),
        )

        LoadButton(
            x(222f), y(24f), x(380f), y(60f),
            text = if (isSignUp) "SIGN UP" else "LOG IN",
            fontSize = fs(44f), spacing = fs(6.2f),
            onClick = null,
        )

        val enabled = !uiState.busy
        val fieldX = x(212f)
        val fieldW = x(400f)
        val fieldFont = fs(24f)
        val fieldSpacing = fs(3f)

        if (!isSignUp) {
            AuthTextField(
                value = email, onValueChange = { email = it; viewModel.clearMessage() },
                placeholder = "EMAIL",
                left = fieldX, top = y(112f), width = fieldW, height = y(46f),
                fontSize = fieldFont, spacing = fieldSpacing,
                enabled = enabled, keyboardType = KeyboardType.Email, imeAction = ImeAction.Next,
            )
            AuthTextField(
                value = password, onValueChange = { password = it; viewModel.clearMessage() },
                placeholder = "PASSWORD",
                left = fieldX, top = y(168f), width = fieldW, height = y(46f),
                fontSize = fieldFont, spacing = fieldSpacing,
                enabled = enabled, isPassword = true, imeAction = ImeAction.Done,
                onDone = { viewModel.signIn(email, password) },
            )
            LoadButton(
                x(412f), y(222f), x(200f), y(30f),
                text = "FORGOT PASSWORD?", fontSize = fs(17f), spacing = fs(1.4f),
                onClick = { if (enabled) viewModel.sendPasswordReset(email) },
            )
        } else {
            AuthTextField(
                value = email, onValueChange = { email = it; viewModel.clearMessage() },
                placeholder = "EMAIL",
                left = fieldX, top = y(98f), width = fieldW, height = y(42f),
                fontSize = fieldFont, spacing = fieldSpacing,
                enabled = enabled, keyboardType = KeyboardType.Email, imeAction = ImeAction.Next,
            )
            AuthTextField(
                value = password, onValueChange = { password = it; viewModel.clearMessage() },
                placeholder = "PASSWORD",
                left = fieldX, top = y(148f), width = fieldW, height = y(42f),
                fontSize = fieldFont, spacing = fieldSpacing,
                enabled = enabled, isPassword = true, imeAction = ImeAction.Next,
            )
            AuthTextField(
                value = confirmPassword, onValueChange = { confirmPassword = it; viewModel.clearMessage() },
                placeholder = "CONFIRM PASSWORD",
                left = fieldX, top = y(198f), width = fieldW, height = y(42f),
                fontSize = fieldFont, spacing = fieldSpacing,
                enabled = enabled, isPassword = true, imeAction = ImeAction.Done,
                onDone = { viewModel.signUp(email, password, confirmPassword) },
            )
        }

        val error = uiState.error
        val message = error ?: uiState.notice
        if (message != null) {
            Box(
                Modifier.offset(x(112f), y(if (isSignUp) 246f else 258f)).size(x(600f), y(40f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = message,
                    maxLines = 2,
                    textAlign = TextAlign.Center,
                    style = TextStyle(
                        brush = if (error != null) ErrorGradient else LoadGradient,
                        fontSize = fs(20f),
                        fontWeight = FontWeight.Bold,
                        fontFamily = GameFont,
                        letterSpacing = fs(1.4f),
                    ),
                )
            }
        }

        LoadButton(
            x(312f), y(if (isSignUp) 292f else 300f), x(200f), y(if (isSignUp) 48f else 52f),
            text = when {
                uiState.busy -> "WAIT..."
                isSignUp -> "SIGN UP"
                else -> "LOG IN"
            },
            fontSize = fs(if (isSignUp) 30f else 32f), spacing = fs(4.4f),
            onClick = {
                if (!uiState.busy) {
                    if (isSignUp) viewModel.signUp(email, password, confirmPassword)
                    else viewModel.signIn(email, password)
                }
            },
        )

        LoadButton(
            x(40f), y(350f), x(160f), y(34f),
            text = if (isSignUp) "LOG IN" else "SIGN UP",
            fontSize = fs(24f), spacing = fs(3.3f),
            onClick = { if (!uiState.busy) switchMode(!isSignUp) },
        )
        LoadButton(
            x(669f), y(350f), x(115f), y(34f),
            text = "LEAVE", fontSize = fs(26f), spacing = fs(3.6f),
            onClick = onLeave,
        )
    }
}

@Composable
private fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    left: Dp, top: Dp, width: Dp, height: Dp,
    fontSize: TextUnit, spacing: TextUnit,
    enabled: Boolean,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onDone: () -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    val style = TextStyle(
        brush = LoadGradient,
        fontSize = fontSize,
        fontWeight = FontWeight.Bold,
        fontFamily = GameFont,
        letterSpacing = spacing,
        textAlign = TextAlign.Center,
    )
    Box(
        Modifier
            .offset(left, top)
            .size(width, height)
            .clip(RoundedCornerShape(14.dp))
            .creamCard(RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        BasicTextField(
            value = value,
            onValueChange = { onValueChange(it.replace("\n", "")) },
            enabled = enabled,
            singleLine = true,
            textStyle = style,
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (isPassword) KeyboardType.Password else keyboardType,
                imeAction = imeAction,
            ),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Next) },
                onDone = {
                    focusManager.clearFocus()
                    onDone()
                },
            ),
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            decorationBox = { inner ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (value.isEmpty()) Text(placeholder, style = style, maxLines = 1, softWrap = false)
                    inner()
                }
            },
        )
    }
}

@Composable
fun AuthLoadingScreen() {
    Box(
        Modifier.fillMaxSize().background(GameCream),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "LOADING...",
            style = TextStyle(
                brush = LoadGradient,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = GameFont,
                letterSpacing = 4.sp,
            ),
        )
    }
}
