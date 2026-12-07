package com.eliasrvjimenez.booktracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.eliasrvjimenez.booktracker.ui.BookViewModel
import com.eliasrvjimenez.booktracker.ui.navigation.BookTrackerNavHost
import com.eliasrvjimenez.booktracker.ui.theme.BookTrackerTheme

class MainActivity : ComponentActivity() {

    private val bookViewModel: BookViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BookTrackerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    BookTrackerNavHost(viewModel = bookViewModel)
                }
            }
        }
    }
}
