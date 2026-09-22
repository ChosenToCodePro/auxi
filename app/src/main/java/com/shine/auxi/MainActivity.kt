package com.shine.auxi

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.shine.auxi.screens.AddAssesment
import com.shine.auxi.ui.theme.AuxiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AuxiTheme {
                MainAppScreen()
            }
        }
    }
}
@Preview(
    name = "Light Mode",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = false
)
@Composable
fun BlockPreview(){
    AuxiTheme{
        MainAppScreen()
    }
}
@Preview(
    name = "Dark Mode",
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = false
)
@Composable
fun GreetingPreview() {
    AuxiTheme {
        AddAssesment()
    }
}