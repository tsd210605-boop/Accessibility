package com.example.androidthingy

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import androidx.activity.ComponentActivity
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.androidthingy.ui.theme.AndroidThingyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val btnOpenSettings = findViewById<Button>(R.id.btnOpenSettings)
        val btnTestProfile1 = findViewById<Button>(R.id.btnTestProfile1)
        val btnTestProfile2 = findViewById<Button>(R.id.btnTestProfile2)

        android.util.Log.d("MainActivity", "Buttons found: p1=${btnTestProfile1 != null}, p2=${btnTestProfile2 != null}")

        btnOpenSettings.setOnClickListener {
            // Open Accessibility Settings to enable the service
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            startActivity(intent)
        }

        btnTestProfile1.setOnClickListener {
            if (MyAccessibilityService.instance == null) {
                android.widget.Toast.makeText(this, "LỖI: Service chưa chạy. Hãy bật Trợ năng!", android.widget.Toast.LENGTH_LONG).show()
            }
            openFacebookProfile("61565276079902")
        }

        btnTestProfile2.setOnClickListener {
            if (MyAccessibilityService.instance == null) {
                android.widget.Toast.makeText(this, "LỖI: Service chưa chạy. Hãy bật Trợ năng!", android.widget.Toast.LENGTH_LONG).show()
            }
            openFacebookProfile("dothituyetmai366")
        }
    }

    private fun openFacebookProfile(profileIdOrUsername: String) {
        val url = if (profileIdOrUsername.all { it.isDigit() }) {
            "fb://profile/$profileIdOrUsername"
        } else {
            "fb://facewebmodal/f?href=https://www.facebook.com/$profileIdOrUsername"
        }
        
        val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))
        try {
            startActivity(intent)
            // Trigger the workflow in the service
            MyAccessibilityService.instance?.startFacebookWorkflow()
        } catch (e: Exception) {
            // If FB app is not installed, open in browser
            val browserIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.facebook.com/$profileIdOrUsername"))
            startActivity(browserIntent)
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    AndroidThingyTheme {
        Greeting("Android")
    }
}