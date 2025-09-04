package com.example.ldsampleappandroid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ldsampleappandroid.ui.theme.LDSampleAppAndroidTheme
import com.launchdarkly.sdk.*
import com.launchdarkly.sdk.android.*
import java.util.Properties
import java.io.InputStream

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        //val ldMobileKey = "mob-0eac32e0-cc41-4f56-8d0f-ceacf23bd9e0"
        val props = Properties()
        var inputStream: InputStream? = null
        try {
            inputStream = resources.openRawResource(R.raw.secrets)
            props.load(inputStream)
        } finally {
            inputStream?.close() // Ensure the stream is closed
        }

        val ldMobileKey = props.getProperty("LD_MOBILE_KEY")
        val ldConfig: LDConfig = LDConfig.Builder(LDConfig.Builder.AutoEnvAttributes.Enabled)
            .mobileKey(ldMobileKey)
            .build()
        val userContext = LDContext.builder("user-018e7bd4-ab96-782e-87b0-b1e32082b481")
            .kind("user")
            .name("Miriam Wilson")
            .set("language", "en")
            .set("tier", "premium")
            .set("userId", "mwilson")
            .set("role", "developer")
            .set("email", "miriam.wilson@example.com")
            .build()
        val devContext = LDContext.builder("device-018e7bd4-ab96-782e-87b0-b1e32082b481")
            .kind("device")
            .set("os", "macOS")
            .set("osVersion", "15.6")
            .set("model", "MacBook Pro")
            .set("manufacturer", "Apple")
            .build()
        val context = LDContext.multiBuilder()
            .add(userContext)
            .add(devContext)
            .build()
        LDClient.init(application, ldConfig, context, 0)

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LDSampleAppAndroidTheme {
                ContentView()
            }
        }
    }
}

@Composable
fun ContentView() {
    val client = remember { LDClient.get() }
    val flag1 = "first-feature"
    val flag2 = "second-feature"
    val flag3 = "third-feature"

    var ffFirstColor by remember { mutableStateOf(Color.Red) }
    var ffSecondColor by remember { mutableStateOf(Color.Red) }
    var ffThirdColor by remember { mutableStateOf(Color.Red) }

    ffFirstColor = if (client.boolVariation(flag1, false)) Color.Green else Color.Red
    ffSecondColor = if (client.boolVariation(flag2, false)) Color.Green else Color.Red
    ffThirdColor = if (client.boolVariation(flag3, false)) Color.Green else Color.Red

    val listener1 = FeatureFlagChangeListener { key ->
        if (key == flag1) {
            ffFirstColor = if (client.boolVariation(flag1, false)) Color.Green else Color.Red
        }
    }
    val listener2 = FeatureFlagChangeListener { key ->
        if (key == flag2) {
            ffSecondColor = if (client.boolVariation(flag2, false)) Color.Green else Color.Red
        }
    }
    val listener3 = FeatureFlagChangeListener { key ->
        if (key == flag3) {
            ffThirdColor = if (client.boolVariation(flag3, false)) Color.Green else Color.Red
        }
    }

    client.registerFeatureFlagListener(flag1, listener1)
    client.registerFeatureFlagListener(flag2, listener2)
    client.registerFeatureFlagListener(flag3, listener3)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text("LaunchDarkly App", fontSize = 32.sp, fontWeight = FontWeight.Bold)

        Spacer(Modifier.height(12.dp))

        Image(
            painter = painterResource(id = R.drawable.cityscape), // add cityscape.png to res/drawable
            contentDescription = "Cityscape",
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        )

        Spacer(Modifier.height(8.dp))

        FeatureRow(color = ffFirstColor, label = "First Feature")
        FeatureRow(color = ffSecondColor, label = "Second Feature")
        FeatureRow(color = ffThirdColor, label = "Third Feature")

        // Hidden crash button analog; keep but not visible
        Box(modifier = Modifier.height(0.dp)) {
            Button(onClick = { /* crash action */ }, modifier = Modifier.padding(8.dp)) {
                Text("Crash Now", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.Red)
            }
        }

        Spacer(Modifier.weight(1f))
    }
}


@Composable
private fun FeatureRow(color: Color, label: String) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Capsule
        Box(
            modifier = Modifier
                .size(width = 50.dp, height = 16.dp)
                .clip(RoundedCornerShape(50)) // "capsule" shape
                .background(color)
        )
        Spacer(Modifier.width(12.dp))
        Text(label, fontSize = 24.sp)
        Spacer(Modifier.weight(1f))
    }
}

@Preview(showBackground = true)
@Composable
fun ContentViewPreview() {
    LDSampleAppAndroidTheme {
        ContentView()
    }
}