package com.example.ui.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.MenuItem
import com.example.model.Review
import com.example.model.formatCurrency
import com.example.ui.components.FoodImage
import com.example.ui.components.StatusPill
import com.example.ui.theme.BrandWhite
import com.example.ui.theme.DeepPurple
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LightPink
import com.example.ui.theme.LightPurple
import com.example.ui.theme.MonoNumericStyle
import com.example.ui.theme.PriceBadgeBackground
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.SoftPink
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningContainer

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DishDetailSheet(
    dish: MenuItem,
    reviews: List<Review>,
    onDismiss: () -> Unit,
    onAddToCart: (
        quantity: Int,
        unitPriceKobo: Long,
        portionSize: String,
        selectedProtein: String,
        selectedExtras: List<String>,
        specialNotes: String
    ) -> Unit,
    onSubmitReview: (rating: Long, comment: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val portionList = dish.portionSizes.ifEmpty { listOf("Regular") }
    val proteinList = dish.proteinOptions.ifEmpty { listOf("Standard Chef Selection") }

    var selectedPortion by remember(dish.id) { mutableStateOf(portionList.first()) }
    var selectedProtein by remember(dish.id) { mutableStateOf(proteinList.first()) }
    val selectedExtras = remember(dish.id) { mutableStateListOf<String>() }
    var specialNotes by remember(dish.id) { mutableStateOf("") }
    var quantity by remember(dish.id) { mutableIntStateOf(1) }

    var showReviewBox by remember { mutableStateOf(false) }
    var reviewRating by remember { mutableIntStateOf(5) }
    var reviewComment by remember { mutableStateOf("") }

    fun extractSurchargeKobo(label: String): Long {
        val match = Regex("""\+₦([\d,]+)""").find(label) ?: return 0L
        val digits = match.groupValues[1].replace(",", "")
        return (digits.toLongOrNull() ?: 0L) * 100L
    }

    val extrasList = dish.extras.map { raw ->
        val parts = raw.split(":")
        val label = parts.getOrNull(0)?.trim().orEmpty()
        val price = parts.getOrNull(1)?.trim()?.toLongOrNull() ?: 0L
        label to price
    }.filter { it.first.isNotBlank() }

    val unitPriceKobo = dish.effectivePriceKobo +
        extractSurchargeKobo(selectedPortion) +
        extractSurchargeKobo(selectedProtein) +
        extrasList.filter { selectedExtras.contains(it.first) }.sumOf { it.second }

    val totalPriceKobo = unitPriceKobo * quantity

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BrandWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(18.dp))
            ) {
                FoodImage(
                    imageKey = dish.imageKey,
                    imageUrl = dish.imageUrl,
                    contentDescription = dish.name,
                    modifier = Modifier.fillMaxWidth().height(200.dp)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Surface(shape = RoundedCornerShape(50), color = Color.Black.copy(alpha = 0.55f)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.padding(6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(label = dish.categoryName, containerColor = LightPurple, contentColor = DeepPurple)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${dish.prepMinutes} mins", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.width(10.dp))
                    Icon(Icons.Rounded.Star, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("${dish.rating} (${dish.reviewCount})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(text = dish.name, style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = dish.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (dish.ingredients.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text("Ingredients", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    dish.ingredients.forEach { ing ->
                        StatusPill(label = ing, containerColor = LightPink, contentColor = DeepPurple)
                    }
                }
            }

            if (dish.allergens.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = WarningContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Allergens: ${dish.allergens.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarningAmber,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(14.dp))

            // Portion size selector
            Text("1. Choose Portion Size", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(6.dp))
            portionList.forEach { portion ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedPortion = portion }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedPortion == portion,
                        onClick = { selectedPortion = portion },
                        colors = RadioButtonDefaults.colors(selectedColor = RoyalPurple)
                    )
                    Text(text = portion, style = MaterialTheme.typography.bodyMedium)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            // Protein / Variant selector
            Text("2. Choose Protein / Variant", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(6.dp))
            proteinList.forEach { protein ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedProtein = protein }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedProtein == protein,
                        onClick = { selectedProtein = protein },
                        colors = RadioButtonDefaults.colors(selectedColor = RoyalPurple)
                    )
                    Text(text = protein, style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (extrasList.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text("3. Optional Sides & Extras", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(6.dp))
                extrasList.forEach { (extraName, priceKobo) ->
                    val checked = selectedExtras.contains(extraName)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (checked) selectedExtras.remove(extraName) else selectedExtras.add(extraName)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    if (isChecked) selectedExtras.add(extraName) else selectedExtras.remove(extraName)
                                },
                                colors = CheckboxDefaults.colors(checkedColor = RoyalPurple)
                            )
                            Text(text = extraName, style = MaterialTheme.typography.bodyMedium)
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = PriceBadgeBackground,
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Text(
                                text = "+${formatCurrency(priceKobo)}",
                                style = MonoNumericStyle,
                                fontWeight = FontWeight.Bold,
                                color = DeepPurple,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = specialNotes,
                onValueChange = { specialNotes = it },
                label = { Text("Kitchen instructions (e.g. extra spicy, no onions)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Quantity & Add to Cart CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (quantity > 1) quantity-- }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity")
                        }
                        Text(
                            text = quantity.toString(),
                            style = MonoNumericStyle,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        IconButton(onClick = { if (quantity < 20) quantity++ }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase quantity")
                        }
                    }
                }

                Button(
                    onClick = {
                        onAddToCart(
                            quantity,
                            unitPriceKobo,
                            selectedPortion,
                            selectedProtein,
                            selectedExtras.toList(),
                            specialNotes
                        )
                        onDismiss()
                    },
                    enabled = dish.available && dish.stockCount > 0L,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("add_to_cart_button")
                ) {
                    Text(
                        text = if (dish.available && dish.stockCount > 0L) {
                            "Add • ${formatCurrency(totalPriceKobo)}"
                        } else {
                            "Currently Unavailable"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(14.dp))

            // Customer Reviews & Submit Review
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Guest Reviews (${reviews.size})", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { showReviewBox = !showReviewBox }) {
                    Text(if (showReviewBox) "Cancel" else "Write Review")
                }
            }

            if (showReviewBox) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = LightPurple.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Rating: ", style = MaterialTheme.typography.labelMedium)
                            (1..5).forEach { star ->
                                IconButton(
                                    onClick = { reviewRating = star },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = "$star stars",
                                        tint = if (star <= reviewRating) GoldAccent else Color.LightGray
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = reviewComment,
                            onValueChange = { reviewComment = it },
                            label = { Text("Share your experience...") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                if (reviewComment.isNotBlank()) {
                                    onSubmitReview(reviewRating.toLong(), reviewComment)
                                    reviewComment = ""
                                    showReviewBox = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalPurple)
                        ) {
                            Text("Post Review")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            if (reviews.isEmpty()) {
                Text(
                    text = "Be the first guest to review ${dish.name}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                reviews.take(5).forEach { rev ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LightPink.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, SoftPink),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(rev.authorName, style = MaterialTheme.typography.titleSmall)
                                Text("★ ${rev.rating}/5", style = MaterialTheme.typography.labelMedium, color = GoldAccent, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                            if (rev.adminReply.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Restaurant Reply: ${rev.adminReply}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DeepPurple,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
