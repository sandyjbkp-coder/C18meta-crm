package com.example.metaads.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Surface
import androidx.lifecycle.ViewModelProvider
import com.example.metaads.data.MetaRepository

class MainActivity : ComponentActivity() {

    private val viewModel: MetaViewModel by lazy {
        ViewModelProvider(this, ViewModelFactory(MetaRepository(this)))[MetaViewModel::class.java]
    }

    private val loginLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.getStringExtra(com.example.metaads.auth.AuthManager.EXTRA_AUTH_CODE)
                ?.let(viewModel::onAuthCode)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            Surface {
                MetaScreen(viewModel = viewModel, onLogin = { loginLauncher.launch(viewModel.loginIntent()) })
            }
        }
    }
}
