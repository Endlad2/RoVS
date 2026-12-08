package rovs.censorship.ru.ui.legacy.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp

@Immutable
object RovsShapes {
    val Small = RoundedCornerShape(22.dp)
    val Control = RoundedCornerShape(percent = 50)
    val Card = RoundedCornerShape(34.dp)
    val LargeCard = RoundedCornerShape(42.dp)
    val Dialog = RoundedCornerShape(40.dp)
    val Pill = RoundedCornerShape(percent = 50)
}

val RovsMaterialShapes = Shapes(
    extraSmall = RovsShapes.Small,
    small = RovsShapes.Small,
    medium = RovsShapes.Control,
    large = RovsShapes.Card,
    extraLarge = RovsShapes.Dialog,
)
