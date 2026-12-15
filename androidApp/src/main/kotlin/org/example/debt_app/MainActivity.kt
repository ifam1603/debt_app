package org.example.debt_app


import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import data.DebtRepository
import data.StorageProvider


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        StorageProvider.storage = AndroidStorage(applicationContext)
        DebtRepository.load()
        super.onCreate(savedInstanceState)
        setContent { App() }
    }
}