package io.github.m201200.anime365.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.m201200.anime365.components.MainButton
import io.github.m201200.anime365.shared.R
import io.github.m201200.anime365.shared.Session
import io.github.m201200.anime365.shared.login.LoginViewModel

@Composable
fun LoginScreen(session: Session, onGuest: () -> Unit) {
    val model = viewModel { LoginViewModel(session) }
    LoginContent(model.isBusy, model.error, model::login, onGuest)
}

@Composable
internal fun LoginContent(
    isBusy: Boolean,
    error: Int?,
    onLogin: (email: String, password: String) -> Unit,
    onGuest: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    val password = remember { TextFieldState() }
    val isFilled = email.isNotBlank() && password.text.isNotEmpty()
    val submit = { onLogin(email, password.text.toString()) }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val fieldModifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
        Image(painterResource(R.drawable.logo), stringResource(R.string.app_name), Modifier.height(56.dp))
        Text(
            stringResource(R.string.unofficial),
            Modifier.padding(bottom = 16.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedTextField(
            email,
            { email = it },
            fieldModifier.semantics { contentType = ContentType.EmailAddress },
            label = { Text(stringResource(R.string.login_email)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            singleLine = true,
        )
        OutlinedSecureTextField(
            password,
            fieldModifier.semantics { contentType = ContentType.Password },
            label = { Text(stringResource(R.string.login_password)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            onKeyboardAction = { if (isFilled) submit() },
        )
        if (error != null) Text(stringResource(error), color = MaterialTheme.colorScheme.error)
        MainButton(submit, fieldModifier, enabled = isFilled && !isBusy) {
            Text(stringResource(R.string.login_action))
        }
        TextButton(
            onGuest,
            fieldModifier,
            enabled = !isBusy,
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        ) {
            Text(stringResource(R.string.login_guest))
        }
    }
}
