// ToggleWear Mini: the screen.
//
// These functions only show the values in the Store. There are no
// LaunchDarkly calls in this file. The "Add to cart" buttons call
// addToCart() in Store.kt. Compose draws a part of the screen again
// when a Store value it uses changes, so the screen updates as soon as a
// flag changes.

package com.example.ldsampleappandroid

import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

// The colours of the ToggleWear web page.
val Lime = Color(0xFFDDFF46)
val BrandBlue = Color(0xFF405BFF)
val Sky = Color(0xFF3DD6F5)
val Ink = Color(0xFF191919)
val NavBarColor = Color(0xFF101010)
val DarkPanel = Color(0xFF2C2C2C)
val GrayText = Color(0xFF6D6E71)
val MutedText = Color(0xFFA7A9AC)

@Composable
fun StoreScreen(store: Store) {
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var bestSellersTop by remember { mutableIntStateOf(0) }

    MaterialTheme {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(Ink)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(scroll)
                // Lets UI tests find parts of the screen by their test tag.
                .semantics { testTagsAsResourceId = true },
        ) {
            Column {
                AnnouncementBar(store)
                NavBar(store)
                Hero(shopSwag = { scope.launch { scroll.animateScrollTo(bestSellersTop) } })
            }

            // Flag: earlyAccessDrop. The section is only shown when it is true.
            if (store.earlyAccessDrop) {
                Panel(background = Lime, modifier = Modifier.testTag("early-access")) {
                    Eyebrow("Early access")
                    Heading("The new drop, before everyone else.")
                    ProductGrid(store.products.filter { it.earlyAccess }, store::addToCart)
                }
            }

            // Flag: memberPricing. It decides whether products have a member price.
            Panel(
                background = Color.White,
                modifier = Modifier.onGloballyPositioned { bestSellersTop = it.positionInParent().y.toInt() },
            ) {
                Heading("Best sellers")
                ProductGrid(store.products, store::addToCart)
            }

            UnderTheHood(store)

            Text(
                text = "ToggleWear Mini is a LaunchDarkly sample app. Nothing here is really for sale.",
                fontSize = 13.sp,
                color = MutedText,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
            )
        }
    }
}

// --- Flag: announcementOffer (string) ---------------------------------------

@Composable
fun AnnouncementBar(store: Store) {
    // What each value of the announcementOffer flag looks like on the screen.
    val text = store.message ?: when (store.announcementOffer) {
        "first-order-discount" -> "New customer, new perks: 10% off your first order. Use code WELCOME"
        "member-message" -> "Loyalty status: activated. Enjoy early access and member-only pricing."
        else -> "Free shipping on swag orders over \$75 USD"
    }
    val background = when (store.announcementOffer) {
        "first-order-discount" -> Sky
        "member-message" -> BrandBlue
        else -> Lime
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp)
            .background(background)
            .padding(vertical = 8.dp, horizontal = 16.dp),
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center,
            color = if (store.announcementOffer == "member-message") Color.White else Ink,
            modifier = Modifier.testTag("announcement"),
        )
    }
}

// --- The "Shop as" menu -----------------------------------------------------

@Composable
fun NavBar(store: Store) {
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(NavBarColor)
            .padding(start = 16.dp, end = 4.dp)
            .heightIn(min = 64.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = null,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = "ToggleWear",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            modifier = Modifier.padding(start = 8.dp),
        )
        Spacer(Modifier.weight(1f))
        Text("Shop as", fontSize = 15.sp, color = MutedText)

        Box {
            TextButton(
                onClick = { menuOpen = true },
                enabled = !store.switching,
                modifier = Modifier.testTag("shopper-select"),
            ) {
                Text(store.shopper.name, fontSize = 15.sp, color = Color.White, maxLines = 1)
                Text(" ▾", fontSize = 15.sp, color = Color.White, modifier = Modifier.clearAndSetSemantics {})
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                for (shopper in SHOPPERS) {
                    DropdownMenuItem(
                        text = { Text(shopper.name) },
                        onClick = {
                            menuOpen = false
                            // switchShopper() is in Store.kt.
                            store.switchShopper(shopper)
                        },
                    )
                }
            }
        }
    }
}

// --- The rest of the screen -------------------------------------------------

@Composable
fun Hero(shopSwag: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp, horizontal = 24.dp),
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            Eyebrow("LaunchDarkly swag")
            Text(
                text = "Official swag for all Control Freaks.",
                fontSize = 36.sp,
                lineHeight = 42.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
        }
        Button(
            onClick = shopSwag,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Ink),
            modifier = Modifier.padding(top = 28.dp),
        ) {
            Text("Shop swag", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(6.dp))
        }
        Image(
            painter = painterResource(R.drawable.hero),
            contentDescription = "A person wearing a black ToggleWear hoodie",
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .padding(top = 40.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp)),
        )
    }
}

// As many columns as fit, each at least 140 wide.
@Composable
fun ProductGrid(products: List<Product>, addToCart: (Product) -> Unit) {
    BoxWithConstraints {
        val columns = ((maxWidth + 20.dp) / (140.dp + 20.dp)).toInt().coerceAtLeast(1)

        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            for (row in products.chunked(columns)) {
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    for (product in row) {
                        ProductCard(product, addToCart, Modifier.weight(1f))
                    }
                    // Keep the cards the same width when the last row is not full.
                    repeat(columns - row.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun ProductCard(product: Product, addToCart: (Product) -> Unit, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        // Screen readers read the card as one item.
        modifier = modifier.semantics(mergeDescendants = true) {},
    ) {
        Image(
            painter = painterResource(product.image),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(400f / 568f)
                .clip(RoundedCornerShape(16.dp)),
        )
        Text(product.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))

        if (product.memberPrice != null) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = GrayText, textDecoration = TextDecoration.LineThrough)) {
                        append("\$${product.price}")
                    }
                    append(" \$${product.memberPrice} USD")
                },
                fontSize = 15.sp,
            )
            Text(
                text = "Member price",
                fontSize = 11.sp,
                lineHeight = 14.sp,
                color = Color.White,
                modifier = Modifier
                    .background(BrandBlue, CircleShape)
                    .padding(vertical = 2.dp, horizontal = 8.dp),
            )
        } else {
            Text("\$${product.price} USD", fontSize = 15.sp)
        }

        // addToCart() is in Store.kt.
        OutlinedButton(
            onClick = { addToCart(product) },
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Ink),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink),
            modifier = Modifier.padding(top = 6.dp),
        ) {
            Text("Add to cart", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

// --- "What LaunchDarkly sees" panel -----------------------------------------

@Composable
fun UnderTheHood(store: Store) {
    Panel(background = DarkPanel) {
        Eyebrow("Under the hood")
        Heading("What LaunchDarkly sees")

        Column(verticalArrangement = Arrangement.spacedBy(32.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SubHeading("Context")
                Code(store.context, Modifier.testTag("context-view"))
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SubHeading("Flags")
                FlagRow("Flag key", "Value", "Reason", FontWeight.Bold)
                for (flag in store.flags) {
                    FlagRow(flag.key, flag.value, flag.reason, tag = "flag-${flag.key}")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.testTag("change-log")) {
                SubHeading("Change listener log")
                for (line in store.changeLog) {
                    Code(line)
                }
                Code(
                    text = "Change a flag in LaunchDarkly, or switch shoppers, and the changes show up here.",
                    color = MutedText,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.testTag("event-log")) {
                SubHeading("Custom event log")
                for (line in store.eventLog) {
                    Code(line)
                }
                Code(
                    text = "Add something to your cart, and the event sent to LaunchDarkly shows up here.",
                    color = MutedText,
                )
            }
        }
    }
}

@Composable
fun FlagRow(key: String, value: String, reason: String, weight: FontWeight = FontWeight.Normal, tag: String = "") {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        // Screen readers read the row as one item.
        modifier = Modifier
            .semantics(mergeDescendants = true) {}
            .testTag(tag),
    ) {
        // Each column is as wide as its longest text needs. On a narrow
        // screen, a long text goes onto a second line. The letters have no
        // extra space between them, so the three columns fit on a phone.
        for ((text, width) in listOf(key to 17f, value to 20f, reason to 22f)) {
            Text(
                text = text,
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                lineHeight = 12.sp,
                letterSpacing = 0.sp,
                fontWeight = weight,
                modifier = Modifier.weight(width),
            )
        }
    }
}

// --- Small building blocks --------------------------------------------------

@Composable
fun Panel(background: Color, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .padding(horizontal = 10.dp)
            .fillMaxWidth()
            .background(background, RoundedCornerShape(30.dp))
            .padding(vertical = 32.dp, horizontal = 24.dp),
    ) {
        // The text colour for everything inside the panel.
        CompositionLocalProvider(LocalContentColor provides if (background == DarkPanel) Color.White else Ink) {
            content()
        }
    }
}

@Composable
fun Eyebrow(text: String) {
    Text(
        text = text.uppercase(),
        fontSize = 12.sp,
        fontFamily = FontFamily.Monospace,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(bottom = 12.dp),
    )
}

@Composable
fun Heading(text: String) {
    Text(
        text = text,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .padding(bottom = 24.dp)
            .semantics { heading() },
    )
}

@Composable
fun SubHeading(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        color = Lime,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
fun Code(text: String, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    Text(
        text = text,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFamily = FontFamily.Monospace,
        color = color,
        modifier = modifier,
    )
}

@Preview
@Composable
fun StoreScreenPreview() {
    StoreScreen(Store())
}
