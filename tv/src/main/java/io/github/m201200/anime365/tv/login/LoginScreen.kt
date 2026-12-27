package io.github.m201200.anime365.tv.login

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.Session
import io.github.m201200.anime365.shared.Settings
import io.github.m201200.anime365.shared.login.BrowserLoginState
import io.github.m201200.anime365.shared.login.LoginViewModel
import io.github.m201200.anime365.shared.login.browserLoginModel
import io.github.m201200.anime365.tv.components.InputField
import io.github.m201200.anime365.tv.components.MainButton
import io.github.m201200.anime365.tv.components.PlainButton
import io.github.m201200.anime365.tv.components.Spinner
import io.github.m201200.anime365.tv.components.ghostButtonColors

private val loginWidth = 380.dp

private enum class Typing { NONE, EMAIL, PASSWORD }

@Composable
fun LoginScreen(session: Session, settings: Settings, onGuest: () -> Unit) {
    val model = viewModel { LoginViewModel(session) }
    val browserLogin = browserLoginModel(session)
    DisposableEffect(model) { onDispose(model::forgetError) }
    if (browserLogin.state == BrowserLoginState.SigningIn) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Spinner() }
        return
    }
    LoginContent(model.isBusy, model.error, model::login, browserLogin::start, onGuest)
    browserLogin.state?.let {
        QrLoginDialog(it, settings.siteAddress, settings::chooseSite, browserLogin::start, browserLogin::stop)
    }
}

@Composable
internal fun LoginContent(
    isBusy: Boolean,
    error: Int?,
    onLogin: (email: String, password: String) -> Unit,
    onQr: () -> Unit,
    onGuest: () -> Unit,
) {
    val email = rememberTextFieldState()
    val password = remember { TextFieldState() }
    val isFilled = email.text.isNotBlank() && password.text.isNotEmpty()
    val submit = { onLogin(email.text.toString(), password.text.toString()) }
    var isPasswordShown by rememberSaveable { mutableStateOf(false) }
    val qrFocus = remember { FocusRequester() }
    val emailFocus = remember { FocusRequester() }
    val passwordFocus = remember { FocusRequester() }
    var typing by remember { mutableStateOf(Typing.NONE) }
    val textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface)
    val cursor = SolidColor(MaterialTheme.colorScheme.primary)
    val widthModifier = Modifier.width(loginWidth)
    LaunchedEffect(isPasswordShown) { (if (isPasswordShown) emailFocus else qrFocus).requestFocus() }
    BackHandler(isPasswordShown) { isPasswordShown = false }

    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(painterResource(R.drawable.logo), stringResource(R.string.app_name), Modifier.height(48.dp))
        Text(
            stringResource(R.string.unofficial),
            Modifier.padding(bottom = 12.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        MainButton(onQr, widthModifier.focusRequester(qrFocus), enabled = !isBusy) {
            Text(stringResource(R.string.login_qr), Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
        if (isPasswordShown) {
            InputField(
                label = stringResource(R.string.login_email),
                isTyping = typing == Typing.EMAIL,
                onTypingChange = { isTyping ->
                    if (isTyping) {
                        typing = Typing.EMAIL
                    } else if (typing == Typing.EMAIL) {
                        typing = Typing.NONE
                    }
                },
                modifier = widthModifier,
            ) { modifier, decorator ->
                BasicTextField(
                    email,
                    modifier.focusRequester(emailFocus).semantics { contentType = ContentType.EmailAddress },
                    textStyle = textStyle,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                        showKeyboardOnFocus = typing == Typing.EMAIL,
                    ),
                    onKeyboardAction = {
                        typing = Typing.PASSWORD
                        passwordFocus.requestFocus()
                    },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    cursorBrush = cursor,
                    decorator = decorator,
                )
            }
            InputField(
                label = stringResource(R.string.login_password),
                isTyping = typing == Typing.PASSWORD,
                onTypingChange = { isTyping ->
                    if (isTyping) {
                        typing = Typing.PASSWORD
                    } else if (typing == Typing.PASSWORD) {
                        typing = Typing.NONE
                    }
                },
                modifier = widthModifier,
            ) { modifier, decorator ->
                BasicSecureTextField(
                    password,
                    modifier.focusRequester(passwordFocus).semantics { contentType = ContentType.Password },
                    textStyle = textStyle,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                        showKeyboardOnFocus = typing == Typing.PASSWORD,
                    ),
                    onKeyboardAction = { hideKeyboard ->
                        hideKeyboard()
                        if (isFilled) submit()
                    },
                    cursorBrush = cursor,
                    decorator = decorator,
                )
            }
            if (error != null) Text(stringResource(error), color = MaterialTheme.colorScheme.error)
            MainButton(submit, widthModifier, enabled = isFilled && !isBusy) {
                Text(stringResource(R.string.login_action), Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
        } else {
            PlainButton({ isPasswordShown = true }, widthModifier) {
                Text(stringResource(R.string.login_by_password), Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
        }
        PlainButton(onGuest, widthModifier, enabled = !isBusy, colors = ghostButtonColors()) {
            Text(stringResource(R.string.login_guest), Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
    }
}
