package eu.eurise.core.designsystem.component

import android.content.Context
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import eu.eurise.core.designsystem.theme.EuriseThemeExtras

/*
 * Design unico (proposta F2, 13 dicembre 2026): dialoghi, fogli dal basso e menu sono lo stesso vetro opaco. Da Android 12,
 * dove il telefono lo permette, ciò che sta dietro si sfoca e il vetro lascia passare un po' di colore; altrimenti resta
 * quasi pieno, perché senza sfocatura il testo dietro disturberebbe la lettura.
 *
 * `AlertDialog` e `ModalBottomSheet` qui sotto hanno gli stessi nomi e gli stessi parametri di quelli di Material usati
 * nella suite: nelle app basta importare questi al posto di quelli.
 */

/** Vero se il telefono sa sfocare ciò che sta dietro a una finestra (Android 12 e oltre, sfocatura non spenta). */
@Composable
fun rememberWindowBlur(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Build.VERSION.SDK_INT >= 31 && runCatching {
            (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).isCrossWindowBlurEnabled
        }.getOrDefault(false)
    }
}

/**
 * Sfoca ciò che sta dietro alla finestra in cui si trova (un menu, un dialogo, un foglio): da chiamare dentro il loro
 * contenuto, e solo se [rememberWindowBlur] è vero. Non fa nulla sotto Android 12.
 */
@Composable
fun BlurBehind(radius: Int = 26) {
    val view = LocalView.current
    val context = LocalContext.current
    DisposableEffect(view) {
        runCatching {
            val root = view.rootView
            val lp = root.layoutParams as? WindowManager.LayoutParams
            if (lp != null && Build.VERSION.SDK_INT >= 31) {
                lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                lp.blurBehindRadius = radius
                (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).updateViewLayout(root, lp)
            }
        }
        onDispose { }
    }
}

/** Colore del vetro di dialoghi e menu, più o meno trasparente secondo [blur]. */
@Composable
fun glassPanelColor(blur: Boolean): Color {
    val c = EuriseThemeExtras.colors
    val base = if (c.isDark) Color(0xFF242930) else Color(0xFFFDFDFB)
    return base.copy(alpha = if (blur) 0.80f else 0.97f)
}

/** Dialogo della suite: come quello di Material, con il vetro al posto del grigio pieno. */
@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    containerColor: Color = Color.Unspecified,
) {
    val blur = rememberWindowBlur()
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier,
        dismissButton = dismissButton,
        icon = icon,
        // La sfocatura va chiesta da dentro la finestra del dialogo: la porta il titolo, o il testo se manca.
        title = title?.let { t -> { if (blur) BlurBehind(); t() } },
        text = if (title == null) text?.let { t -> { if (blur) BlurBehind(); t() } } else text,
        shape = RoundedCornerShape(28.dp),
        containerColor = if (containerColor == Color.Unspecified) glassPanelColor(blur) else containerColor,
        tonalElevation = 0.dp,
    )
}

/**
 * Foglio dal basso della suite: come quello di Material, con il vetro. I fogli che chiedevano il fondo della schermata
 * (`background` o `surface`) prendono il vetro; quelli con un colore proprio (l'editor delle foto) lo tengono.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModalBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val c = EuriseThemeExtras.colors
    val blur = rememberWindowBlur()
    val plain = containerColor == Color.Unspecified || containerColor == scheme.background || containerColor == scheme.surface ||
        containerColor == scheme.surfaceContainerLow
    val glass = c.groundTop.copy(alpha = if (blur) 0.86f else 1f)
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = if (plain) glass else containerColor,
        contentColor = if (contentColor == Color.Unspecified) scheme.onSurface else contentColor,
        tonalElevation = 0.dp,
        dragHandle = { BottomSheetDefaults.DragHandle(color = scheme.onSurface.copy(alpha = 0.22f)) },
    ) {
        if (blur && plain) BlurBehind()
        content()
    }
}
