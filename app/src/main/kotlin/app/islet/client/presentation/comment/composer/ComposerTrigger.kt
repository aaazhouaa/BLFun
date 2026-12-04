package app.islet.client.ui
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aritxonly.teak.common.material.GlassMaterialRecipe
import com.aritxonly.teak.common.material.TeakGlassSurface
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ComposerTrigger(label: String, onClick: () -> Unit, recipe: GlassMaterialRecipe, backdrop: Backdrop?) {
    TeakGlassSurface(
        modifier = Modifier.fillMaxWidth().height(46.dp).clickable(onClick = onClick),
        shape = ContinuousCornerShape(23.dp),
        recipe = recipe,
        backdrop = backdrop,
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 16.dp),
            style = ComposerTextStyle,
            color = MiuixTheme.colorScheme.onBackgroundVariant,
            maxLines = 1,
        )
    }
}